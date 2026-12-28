package com.smartspend;

import com.google.gson.*;
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.Executors;

// The built-in JDK HTTP server receives requests from React and returns JSON.
public final class BudgetServer {
    private static final Gson JSON = new GsonBuilder().serializeNulls().create();
    private final Database database;
    private final AuthService auth;
    private final Path webRoot;
    private final boolean cloud;
    private final Map<String,Integer> authAttempts = new HashMap<>();
    private long authWindow;
    private int authTotal;
    private BudgetServer(Database database, boolean cloud) {
        this.database=database; this.cloud=cloud; auth=new AuthService(database);
        webRoot=Path.of("../Frontend/dist").toAbsolutePath().normalize();
    }
    public static void main(String[] args) throws Exception {
        boolean cloud=Boolean.parseBoolean(System.getenv().getOrDefault("CLOUD_MODE","false"));
        Database db=new Database(cloud);
        db.initialize();
        var app=new BudgetServer(db,cloud);
        int port=Integer.parseInt(System.getenv().getOrDefault("PORT","8085"));
        HttpServer server=HttpServer.create(new InetSocketAddress(cloud?"0.0.0.0":"127.0.0.1",port),0);
        server.createContext("/api",app::api);
        server.createContext("/",app::staticFile);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("SmartSpend AI | Java + JDBC | "+db.driverName()+" | Account mode");
        System.out.println("Website: http://localhost:"+port+"/");
    }
    // Simple bounded, per-email/global rate limit for password-based endpoints.
    private synchronized boolean allowAuth(String email) {
        long window=Instant.now().getEpochSecond()/60;
        if(window!=authWindow){authWindow=window;authAttempts.clear();authTotal=0;}
        if(authTotal>=60)return false;
        authTotal++;
        String key=email==null?"":email.trim().toLowerCase(Locale.ROOT);
        if(key.length()>254)key="";
        int count=authAttempts.merge(key,1,Integer::sum);
        return count<=8;
    }
    private static String cookie(HttpExchange x) {
        for(String header:x.getRequestHeaders().getOrDefault("Cookie",List.of()))
            for(String item:header.split(";")) {
                String part=item.trim();
                if(part.startsWith("ss_session="))return part.substring("ss_session=".length());
            }
        return null;
    }
    private void sessionCookie(HttpExchange x,String token,int seconds) {
        x.getResponseHeaders().set("Set-Cookie","ss_session="+token+"; Path=/; Max-Age="+seconds+"; HttpOnly; SameSite=Lax"+(cloud?"; Secure":""));
    }
    private static void reply(HttpExchange x,int status,Object value) throws IOException {
        byte[] body=JSON.toJson(value).getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");
        x.getResponseHeaders().set("Cache-Control","no-store");
        x.getResponseHeaders().set("X-Content-Type-Options","nosniff");
        x.sendResponseHeaders(status,body.length);
        try(var out=x.getResponseBody()){out.write(body);}
    }
    private static <T> T body(HttpExchange x,Class<T> type) throws IOException {
        String contentType=x.getRequestHeaders().getFirst("Content-Type");
        if(contentType==null || !contentType.toLowerCase(Locale.ROOT).startsWith("application/json")) throw new IllegalArgumentException("Send Content-Type: application/json.");
        byte[] bytes=x.getRequestBody().readNBytes(32769);
        if(bytes.length>32768) throw new IllegalArgumentException("Request too large.");
        return JSON.fromJson(new String(bytes,StandardCharsets.UTF_8),type);
    }
    private static void notFound(HttpExchange x) throws IOException { reply(x,404,Map.of("message","Not found.")); }
    private static void method(HttpExchange x) throws IOException { reply(x,405,Map.of("message","Method not allowed.")); }
    private record Question(String question){}
    private void api(HttpExchange x) throws IOException {
        try {
            String p=x.getRequestURI().getPath(), m=x.getRequestMethod();
            // Non-GET API requests require a custom same-origin header; no CORS is enabled.
            if(!m.equals("GET") && (!"1".equals(x.getRequestHeaders().getFirst("X-SmartSpend-Request")) ||
                    "cross-site".equals(x.getRequestHeaders().getFirst("Sec-Fetch-Site")))) {
                reply(x,403,Map.of("message","Request not allowed."));return;
            }
            if(p.equals("/api/test")) { if(m.equals("GET"))reply(x,200,Map.of("message","API is working!"));else method(x);return; }
            if(p.equals("/api/auth/register") || p.equals("/api/auth/login")) {
                if(!m.equals("POST")){method(x);return;}
                AuthService.Credentials c=body(x,AuthService.Credentials.class);
                if(!allowAuth(c==null?null:c.email())){reply(x,429,Map.of("message","Too many attempts. Try again in a minute."));return;}
                boolean registering=p.endsWith("/register");
                String id=registering?auth.register(c):auth.login(c);
                if(id==null){reply(x,401,Map.of("message","Incorrect email or password."));return;}
                auth.logout(cookie(x));  // rotate any previous session
                sessionCookie(x,auth.newSession(id),AuthService.SESSION_SECONDS);
                reply(x,registering?201:200,new TransactionRepository(database,id).profile());return;
            }
            if(p.equals("/api/auth/logout")) {
                if(!m.equals("POST")){method(x);return;}
                auth.logout(cookie(x));sessionCookie(x,"",0);reply(x,200,Map.of("message","Signed out."));return;
            }
            String userId=auth.sessionUser(cookie(x));
            if(userId==null){reply(x,401,Map.of("message","Please sign in."));return;}
            var repo=new TransactionRepository(database,userId);
            var service=new FinanceService(repo);
            if(p.equals("/api/auth/me")) { if(m.equals("GET"))reply(x,200,repo.profile());else method(x);return; }
            switch(p) {
              case "/api/all", "/api/transactions" -> {
                if(m.equals("GET")) reply(x,200,repo.findAll());
                else if(m.equals("POST") && p.equals("/api/transactions")) reply(x,201,repo.add(FinanceService.validate(body(x,Transaction.class))));
                else method(x);
              }
              case "/api/add" -> { if(m.equals("POST")) reply(x,201,repo.add(FinanceService.validate(body(x,Transaction.class)))); else method(x); }
              case "/api/balance" -> { if(m.equals("GET")) reply(x,200,service.summary().balance()); else method(x); }
              case "/api/summary" -> { if(m.equals("GET")) reply(x,200,service.summary()); else method(x); }
              case "/api/profile" -> {
                if(m.equals("GET")) reply(x,200,repo.profile());
                else if(m.equals("PUT")) reply(x,200,repo.saveProfile(FinanceService.validate(body(x,Profile.class))));
                else method(x);
              }
              case "/api/insights" -> { if(m.equals("GET")) reply(x,200,service.insights()); else method(x); }
              case "/api/advice" -> { if(m.equals("GET")) reply(x,200,Map.of("message",String.join(" ",service.insights().messages()))); else method(x); }
              case "/api/advisor" -> {
                if(m.equals("POST")) { Question q=body(x,Question.class); reply(x,200,Map.of("message",service.answer(q==null?null:q.question()))); }
                else method(x);
              }
              default -> {
                if(!p.matches("/api/transactions/[0-9]+")) { notFound(x); break; }
                long id=Long.parseLong(p.substring(p.lastIndexOf('/')+1));
                if(m.equals("GET")) { var t=repo.find(id); if(t==null) notFound(x); else reply(x,200,t); }
                else if(m.equals("PUT")) { var t=repo.update(id,FinanceService.validate(body(x,Transaction.class))); if(t==null) notFound(x); else reply(x,200,t); }
                else if(m.equals("DELETE")) { if(repo.delete(id)) reply(x,200,Map.of("message","Deleted.")); else notFound(x); }
                else method(x);
              }
            }
        } catch (IllegalArgumentException | JsonParseException e) {
            reply(x,400,Map.of("message",e instanceof JsonParseException ? "Invalid JSON request." : Objects.toString(e.getMessage(),"Invalid input.")));
        } catch (SQLException e) {
            System.err.println("Database operation failed (SQL state "+e.getSQLState()+").");
            reply(x,500,Map.of("message","Database operation failed. Check the backend terminal."));
        } finally { x.close(); }
    }
    private void staticFile(HttpExchange x) throws IOException {
        try {
            if(!x.getRequestMethod().equals("GET") && !x.getRequestMethod().equals("HEAD")) { method(x); return; }
            String path=x.getRequestURI().getPath();
            Path file=webRoot.resolve(path.substring(1)).normalize();
            if(!file.startsWith(webRoot)) { notFound(x); return; }
            if(!Files.isRegularFile(file)) {
                if(path.contains(".") || path.startsWith("/assets/")) { notFound(x); return; }
                file=webRoot.resolve("index.html");
            }
            if(!Files.isRegularFile(file)) { reply(x,503,Map.of("message","Frontend build missing. Run npm install and npm run build in Frontend.")); return; }
            String f=file.getFileName().toString();
            String mime=f.endsWith(".html")?"text/html; charset=utf-8":f.endsWith(".js")?"application/javascript; charset=utf-8":
                f.endsWith(".css")?"text/css; charset=utf-8":f.endsWith(".svg")?"image/svg+xml":f.endsWith(".png")?"image/png":
                f.endsWith(".ico")?"image/x-icon":f.endsWith(".woff2")?"font/woff2":f.endsWith(".json")?"application/json":"application/octet-stream";
            x.getResponseHeaders().set("Content-Type",mime);
            x.getResponseHeaders().set("Content-Security-Policy","default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; font-src 'self'; connect-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'");
            x.getResponseHeaders().set("Referrer-Policy","no-referrer");
            if(f.endsWith(".html"))x.getResponseHeaders().set("Cache-Control","no-store");
            x.getResponseHeaders().set("X-Content-Type-Options","nosniff");
            if (x.getRequestMethod().equals("HEAD")) { x.sendResponseHeaders(200,-1); return; }
            x.sendResponseHeaders(200,Files.size(file));
            try(var out=x.getResponseBody()){Files.copy(file,out);}
        } finally { x.close(); }
    }
}

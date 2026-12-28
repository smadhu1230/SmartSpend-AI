package com.smartspend;

import com.google.gson.*;
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.Executors;

// The built-in JDK HTTP server receives requests from React and returns JSON.
public final class BudgetServer {
    private static final Gson JSON = new GsonBuilder().serializeNulls().create();
    private final TransactionRepository repo;
    private final FinanceService service;
    private final Path webRoot;
    private final boolean demo;
    private BudgetServer(Database database, boolean demo) {
        this.demo = demo;
        repo = new TransactionRepository(database);
        service = new FinanceService(repo);
        webRoot = Path.of("../Frontend/dist").toAbsolutePath().normalize();
    }
    public static void main(String[] args) throws Exception {
        boolean demo = Boolean.parseBoolean(System.getenv().getOrDefault("PUBLIC_DEMO", "false"));
        Database db = new Database(demo);
        db.initialize();
        var app = new BudgetServer(db, demo);
        if (demo) app.seedDemo();
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT","8085"));
        HttpServer server = HttpServer.create(new InetSocketAddress(demo ? "0.0.0.0" : "127.0.0.1",port),0);
        server.createContext("/api",app::api);
        server.createContext("/",app::staticFile);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("SmartSpend AI | Java + JDBC | "+db.driverName());
        System.out.println("Website: http://localhost:"+port+"/");
        System.out.println("API test: http://localhost:"+port+"/api/test");
        System.out.println("Keep this window open. Press Ctrl+C to stop.");
    }
    // Fictional examples only, created afresh in memory at startup.
    private void seedDemo() throws SQLException {
        repo.saveProfile(new Profile("Demo User", "", new BigDecimal("22000")));
        LocalDate month = LocalDate.now().withDayOfMonth(1);
        for (int i = 2; i >= 0; i--) {
            String date = month.minusMonths(i).toString();
            repo.add(new Transaction(null, "income", new BigDecimal("32000"), "Sample monthly salary", "Salary", date, "completed"));
            repo.add(new Transaction(null, "expense", new BigDecimal("8500"), "Sample monthly rent", "Bills", date, "completed"));
            repo.add(new Transaction(null, "expense", new BigDecimal("4200"), "Sample groceries", "Food", date, "completed"));
            repo.add(new Transaction(null, "expense", new BigDecimal("1800"), "Sample travel", "Travel", date, "completed"));
            repo.add(new Transaction(null, "expense", new BigDecimal("1600"), "Sample shopping", "Shopping", date, "completed"));
        }
    }
    private static void reply(HttpExchange x,int status,Object value) throws IOException {
        byte[] body=JSON.toJson(value).getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");
        x.getResponseHeaders().set("Cache-Control","no-store");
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
            if (demo && !m.equals("GET") && !(p.equals("/api/advisor") && m.equals("POST"))) {
                reply(x, 403, Map.of("message", "Public demo is read-only. Run the project locally to edit data."));
                return;
            }
            switch(p) {
              case "/api/test" -> { if(m.equals("GET")) reply(x,200,Map.of("message","API is working!")); else method(x); }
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
            System.err.println("Database error: "+e.getMessage());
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
            x.getResponseHeaders().set("X-Content-Type-Options","nosniff");
            if (x.getRequestMethod().equals("HEAD")) { x.sendResponseHeaders(200,-1); return; }
            x.sendResponseHeaders(200,Files.size(file));
            try(var out=x.getResponseBody()){Files.copy(file,out);}
        } finally { x.close(); }
    }
}

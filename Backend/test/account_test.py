"""Run against a dedicated test database, never against a user's real database."""
import urllib.request as u, urllib.error, http.cookiejar, json, os, datetime, uuid
base='http://127.0.0.1:'+os.getenv('PORT','8085')
def client():
    return u.build_opener(u.HTTPCookieProcessor(http.cookiejar.CookieJar()))
def request(c,path,method='GET',data=None,status=200,csrf=True,origin=None):
    headers={'Content-Type':'application/json'}
    if csrf:headers['X-SmartSpend-Request']='1'
    if origin:headers['Sec-Fetch-Site']=origin
    req=u.Request(base+path,method=method,data=json.dumps(data).encode() if data is not None else None,headers=headers)
    try:
        with c.open(req,timeout=25) as r:
            assert r.status==status,(path,r.status,status)
            return json.load(r)
    except urllib.error.HTTPError as e:
        assert e.code==status,(path,e.code,status,e.read())
        return None
a,b,guest=client(),client(),client()
assert request(guest,'/api/test')['message']=='API is working!'
for p in ('/api/all','/api/profile','/api/summary','/api/insights','/api/auth/me'):
    request(guest,p,status=401)
suffix=uuid.uuid4().hex[:10]
account={'name':'Test One','email':'one-'+suffix+'@example.com','password':'test-only-long-password-1'}
other={'name':'Test Two','email':'two-'+suffix+'@example.com','password':'test-only-long-password-2'}
request(a,'/api/auth/register','POST',account,403,csrf=False)
request(a,'/api/auth/register','POST',account,403,origin='cross-site')
assert request(a,'/api/auth/register','POST',account,201)['email']==account['email']
request(b,'/api/auth/register','POST',other,201)
request(guest,'/api/auth/register','POST',account,400)
request(guest,'/api/auth/login','POST',dict(account,password='wrong-password'),401)
assert request(a,'/api/all')==[] and request(b,'/api/all')==[]
tx={'type':'income','amount':5000,'description':'Test salary','category':'Salary','date':datetime.date.today().isoformat(),'status':'completed'}
row=request(a,'/api/add','POST',tx,201);p='/api/transactions/'+str(row['id'])
assert request(a,'/api/balance')==5000
assert request(b,'/api/balance')==0
assert request(a,p)['description']=='Test salary'
request(b,p,status=404);request(b,p,'PUT',dict(tx,amount=1),404);request(b,p,'DELETE',status=404)
assert request(a,p)['amount']==5000
request(a,p,'PUT',dict(tx,amount=6000));assert request(a,'/api/balance')==6000
request(a,'/api/add','POST',dict(tx,amount=-1),400)
assert request(a,'/api/profile','PUT',{'name':'Test Renamed','email':other['email'],'monthlyBudget':2500})['email']==account['email']
assert request(b,'/api/profile')['name']=='Test Two'
assert request(a,'/api/insights')['budget']==2500
assert 'message' in request(a,'/api/advisor','POST',{'question':'How much did I spend this month?'})
request(a,'/api/auth/logout','POST');request(a,'/api/all',status=401)
request(a,'/api/auth/login','POST',account);assert request(a,'/api/balance')==6000
request(a,p,'DELETE');assert request(a,'/api/all')==[]
for path in ('/','/transactions','/profile','/insights','/reports'):
    with u.urlopen(base+path,timeout=10) as r:assert b'id="root"' in r.read()
print('PASS: signup, login, logout, unauthorized requests, cross-account isolation, CRUD, private profiles, advice, CSRF and pages.')

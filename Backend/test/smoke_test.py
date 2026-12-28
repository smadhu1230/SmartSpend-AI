"""Run with Python 3 while the backend is running against a fresh test DB."""
import urllib.request as u, json, datetime, urllib.error, os
base="http://127.0.0.1:"+os.getenv("PORT","8085")
def r(path,method='GET',data=None,expected=200):
    req=u.Request(base+path, data=json.dumps(data).encode() if data is not None else None, method=method,headers={'Content-Type':'application/json'})
    try:
        with u.urlopen(req,timeout=10) as resp: status=resp.status; msg=resp.read()
    except urllib.error.HTTPError as e: status=e.code; msg=e.read()
    assert status==expected,(path,status,msg)
    return json.loads(msg)
print(r('/api/test'))
assert r('/api/all')==[], 'Use a new test database, not your real data.'
today=datetime.date.today().isoformat()
r('/api/profile','PUT',{'name':'Test','email':'test@example.com','monthlyBudget':1000})
inc=r('/api/add','POST',{'type':'income','amount':2000,'description':'Salary','date':today,'category':'Salary'},201)
exp=r('/api/add','POST',{'type':'expense','amount':300.25,'description':'Lunch','date':today,'category':'Food'},201)
r('/api/add','POST',{'type':'expense','amount':100,'description':'Pending','date':today,'category':'Other','status':'pending'},201)
assert r('/api/balance')==1699.75
r('/api/transactions/'+str(exp['id']),'PUT',dict(exp,amount=450))
assert r('/api/balance')==1550
assert r('/api/transactions/'+str(exp['id']))['amount']==450
assert r('/api/insights')['budgetUsage']==45
assert '₹450.00' in r('/api/advisor','POST',{'question':'How much did I spend this month?'})['message']
r('/api/add','POST',{'type':'expense','amount':-10},400)
r('/api/transactions/'+str(exp['id']),'DELETE')
assert r('/api/balance')==2000
assert len(r('/api/all'))==2
r('/api/transactions/'+str(exp['id']),expected=404)
for path in ('/','/transactions','/profile','/insights','/reports'):
    with u.urlopen(base+path) as resp: assert resp.status==200 and b'<div id="root">' in resp.read()
print('PASS: real HTTP CRUD, amounts, validation, profile, budget, advisor, static routes.')

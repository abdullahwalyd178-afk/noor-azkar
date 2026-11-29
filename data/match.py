import json,re,urllib.parse,os
from dorar_parse import entries
def norm(s):
    s=re.sub(r'[\u064B-\u065F\u0670\u0640]','',s)
    s=s.replace('أ','ا').replace('إ','ا').replace('آ','ا').replace('ى','ي').replace('ة','ه').replace('ـ','')
    return re.sub(r'[^\u0621-\u064A ]',' ',s).split()
PRI=['الألباني','النووي','ابن حجر','ابن رجب','الذهبي','ابن تيمية','شعيب','ابن باز','ابن عثيمين','ابن القيم','الترمذي','ابن عبدالبر','المنذري','ابن كثير','الحاكم','ابن حبان','البخاري','مسلم']
PRIS=['صحيح البخاري','صحيح مسلم','سنن','موطأ','مسند أحمد','صحيح ابن حبان','صحيح الجامع','صحيح الترغيب','السلسلة الصحيحة','ضعيف','الأربعون','جامع العلوم','رياض الصالحين','حصن','مشكاة','الأذكار']
def score(e):
    s=0
    for i,p in enumerate(PRI):
        if p in e['muhaddith']: s+=30-i; break
    for p in PRIS:
        if p in e['src']: s+=20; break
    return s
def best(key,qfile,k=5):
    q=norm(urllib.parse.unquote(open('/tmp/q/'+qfile+'.txt').read().split('skey=')[1]))
    qs=set(q); out=[]
    for e in entries(key):
        t=set(norm(e['text']))
        r=len(qs&t)/max(1,len(qs))
        if r>=0.75: out.append((r,score(e),e))
    out.sort(key=lambda x:(-x[1]-20*x[0],))
    seen=set();res=[]
    for r,s,e in out:
        kk=(e['muhaddith'],e['src'])
        if kk in seen: continue
        seen.add(kk); res.append(dict(e,ratio=round(r,2)))
    return res[:k], len(out)
if __name__=='__main__':
    names=open('/tmp/names.txt').read().split()
    res={}
    for n in names:
        try: r,c=best(n,n)
        except Exception as ex: r,c=[],-1
        res[n]=r
    json.dump(res,open('matched.json','w'),ensure_ascii=False,indent=1)
    z=[n for n in res if not res[n]]
    print('matched',len(res)-len(z),'unmatched',len(z),z)

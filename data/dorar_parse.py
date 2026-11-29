import json,re
d=json.load(open('/tmp/dorar_all.json'))
def clean(s): return re.sub(r'\s+',' ',re.sub(r'<[^>]*>','',s.replace('<\\/','</').replace('\\/','/').replace('\\n','\n'))).strip()
def entries(k):
    t=d[k]; i=t.find('{"ahadith"')
    if i<0: return []
    t=t[i:]
    out=[]
    for blk in t.split('--------------'):
        blk=blk.replace('<\\/','</').replace('\\n','\n').replace('\\"','"')
        m=re.search(r'\d+\s*-\s*(.*?)</div>',blk,re.S)
        if not m: continue
        def f(lbl):
            mm=re.search(lbl+r':</span>(.*?)(?=\n\s*(?:المحدث|المصدر|الصفحة|خلاصة|الراوي)|\n</div>|$)',blk,re.S)
            return clean(mm.group(1)) if mm else ''
        out.append(dict(text=clean(m.group(1)),rawi=f('الراوي'),muhaddith=f('المحدث'),src=f('المصدر'),page=f('الصفحة أو الرقم'),grade=f('خلاصة حكم المحدث')))
    return out
if __name__=='__main__':
    for k in ('hn41','hq20','a000'):
        e=entries(k); print(k,len(e))
        for x in e[:6]: print(x)

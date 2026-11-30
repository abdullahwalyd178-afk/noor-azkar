import json,re
MARKS=re.compile('[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640\u200B-\u200F\uFEFF\u08D3-\u08FF]')
def skel(t):
    t=MARKS.sub('',t)
    for a,b in (('ٱ','ا'),('أ','ا'),('إ','ا'),('آ','ا'),('ى','ي'),('ئ','ي'),('ؤ','و'),('ة','ه')): t=t.replace(a,b)
    t=t.replace('ا','').replace('ي','').replace('و','')
    return re.sub(r'\s+','',t)
BW=['بسم','لله','لرحمن','لرحم']
def strip_basmala(t):
    w=t.split(' ')
    if len(w)>=4 and [skel(x) for x in w[:4]]==BW:
        return ' '.join(w[4:]), ' '.join(w[:4])
    return t,None

import json,re
Q=json.load(open('/tmp/quran_all.json'))
Z=json.load(open('azkar_v2.json'))
def n(s):
    s=re.sub(r'[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]','',s)
    s=s.replace('أ','ا').replace('إ','ا').replace('آ','ا').replace('ٱ','ا').replace('ى','ي').replace('ة','ه').replace('ۥ','').replace('ۦ','')
    return re.sub(r'[^\u0621-\u064A ]',' ',s)
def nn(s): return ' '.join(n(s).split())
def sim(s,a,b): return ' '.join(Q['%d_%d_sim'%(s,i)] for i in range(a,b+1))
MAP={'z0':(2,255,255),'z24':(2,255,255),'z1':(112,1,4),'z2':(113,1,5),'z3':(114,1,6),'z62':(2,201,201),'z63':(20,25,26),'z64':(20,114,114),'z65':(2,286,286),'z66':(17,24,24),'z67':(25,74,74),'z68':(3,8,8),'z69':(7,23,23),'z70':(2,127,127)}
def norm_item(t):
    t=re.sub(r'\[[^\]]*\]','',t); t=re.sub(r'\([^)]*\)','',t)
    t=re.sub(r'[\u064B-\u065F]','',t)
    t=t.replace('بسم الله الرحمن الرحيم','').replace('أعوذ بالله من الشيطان الرجيم','').replace('...','')
    return nn(t)
for z in Z['items']:
    if z['id']=='z61': z['quran']=False; z['verified']=False; z['quran_check']='ليست آية؛ لم يُوثَّق مصدرها'; continue
    if z['id'] in MAP:
        s,a,b=MAP[z['id']]; src=nn(sim(s,a,b)); it=norm_item(z['text'])
        ok=it.replace(' ','') in src.replace(' ','')
        z['quran_ref']='%d:%d%s'%(s,a,'' if a==b else '-%d'%b); z['quran_check']='مطابق للمصحف (alquran.cloud)' if ok else 'لم يتطابق مع النص: مراجعة'
        print(z['id'],z['quran_ref'],ok)
        if not ok: print('  item:',it[:150],'\n  src :',src[:150])
json.dump(Z,open('azkar_v2.json','w'),ensure_ascii=False,indent=1)

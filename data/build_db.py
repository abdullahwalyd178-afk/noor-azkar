import json,re
m=json.load(open('matched.json'))
def clean(t):
    t=re.sub(r'<br\s*/?>','\n',t); t=re.sub(r'<[^>]+>','',t)
    t=t.replace('&quot;','"').replace('&amp;','&').replace('&nbsp;',' ').replace('&lt;','<').replace('&gt;','>')
    t=re.sub(r'\s*\(\d+\)',' ',t)
    t=re.sub(r'[ \t]+',' ',t)
    return t.strip()
def split(t):
    t=clean(t)
    mm=re.search(r'\n?\s*[\[\(]?\s*(رَوَاهُ|رواه|رَوَاه|أخرجه|أَخْرَجَهُ|رواهما|رَوَاهُمَا)',t)
    if mm and mm.start()>len(t)*0.3:
        return t[:mm.start()].strip(), t[mm.start():].strip(' []\n')
    return t,''
GOOD=('صحيح','حسن','ثابت','جيد','صحه')
BAD=('ضعيف','منكر','موضوع','شاذ','واه')
def tag(g):
    g2=g.replace('ة','ه')
    b=any(x in g for x in BAD); a=any(x in g for x in GOOD)
    if 'بعيد' in g: b=True
    return 'bad' if b and not a else ('good' if a and not b else 'mixed')
out=[]
for f,pre,title in (('nawawi','n','الأربعون النووية'),('qudsi','q','الأحاديث القدسية')):
    for h in json.load(open('/tmp/%s.json'%f))['hadiths']:
        body,tak=split(h['text'])
        # narrator
        nm=re.match(r'^(عَنْ|عن)\s+(.*?)\s*(رَضِيَ|رضي)\s',body)
        narr=nm.group(2).strip(' ،') if nm else ''
        ents=m.get('h%s%02d'%(pre,h['hadithnumber']),[])
        gr=[dict(who=e['muhaddith'],src=e['src'],page=e['page'],grade=e['grade'].strip('[]'),rawi=e['rawi']) for e in ents]
        tags={tag(e['grade']) for e in ents}
        disputed = ('bad' in tags and ('good' in tags or 'mixed' in tags)) 
        out.append(dict(id='%s%d'%(pre,h['hadithnumber']),kind=f,num=h['hadithnumber'],text=body,takhrij=tak,narrator=narr,
                        grades=gr,matched=bool(gr),disputed=disputed))
json.dump(out,open('hadith_v2.json','w'),ensure_ascii=False,indent=1)
print(len(out),sum(o['matched'] for o in out),'disputed:',[o['id'] for o in out if o['disputed']])
print('no takhrij:',[o['id'] for o in out if not o['takhrij']])
print('no narrator:',[o['id'] for o in out if not o['narrator']])
import collections
print(sum(1 for o in out if '<' in o['text']+o['takhrij']),'html left')

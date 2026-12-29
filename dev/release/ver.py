import hashlib,sys
r,v,zh,en=sys.argv[1:5]; b='/home/claude/src/'+r
s=open(b+'/release/version.yml',encoding='utf-8').read(); h=s.split('version:')[0]; d=hashlib.sha256(open(f'{b}/release/{r}.jar','rb').read()).hexdigest()
q=lambda t:'['+', '.join('"%s"'%x for x in t.split('|'))+']'
open(b+'/release/version.yml','w',encoding='utf-8').write(f"{h}version: '{v}'\nneeds: '26.3'\nsha256: {d}\nnotes:\n  zh: {q(zh)}\n  en: {q(en)}\n")
import yaml; print(yaml.safe_load(open(b+'/release/version.yml',encoding='utf-8')))

# Busca en Wikimedia Commons fotos CC0 / dominio público apaisadas y baja miniaturas de 640 px.
# python scripts/commons-buscar.py <carpeta existente> <prefijo> "<búsqueda>" [cuántas]
import sys,json,time,urllib.request,urllib.parse,os,re
UA='fondos-tele/1.0 (uso personal; python-urllib)'
def api(**p):
    p.update(format='json',action='query')
    r=urllib.request.Request('https://commons.wikimedia.org/w/api.php?'+urllib.parse.urlencode(p),headers={'User-Agent':UA})
    return json.load(urllib.request.urlopen(r,timeout=30))
out=sys.argv[1]; tema=sys.argv[2]; q=sys.argv[3]; n=int(sys.argv[4]) if len(sys.argv)>4 else 12
d=api(generator='search',gsrsearch=q+' filetype:bitmap',gsrnamespace=6,gsrlimit=40,prop='imageinfo',
      iiprop='url|size|extmetadata',iiurlwidth=640,iiextmetadatafilter='LicenseShortName|Artist|AttributionRequired')
res=[]
for p in sorted(d.get('query',{}).get('pages',{}).values(),key=lambda x:x.get('index',0)):
    ii=p['imageinfo'][0]; lic=ii['extmetadata'].get('LicenseShortName',{}).get('value','')
    if not re.search(r'CC0|Public domain',lic,re.I): continue
    if ii['width']<1900 or ii['width']<ii['height']*1.3: continue
    res.append((p['title'],lic,ii['width'],ii['height'],ii['thumburl']))
log=open(os.path.join(out,'lista.tsv'),'a',encoding='utf-8')
for k,(t,lic,w,h,u) in enumerate(res[:n]):
    f=os.path.join(out,'%s-%02d.jpg'%(tema,k))
    try:
        open(f,'wb').write(urllib.request.urlopen(urllib.request.Request(u,headers={'User-Agent':UA}),timeout=40).read())
        log.write('%s-%02d\t%s\t%s\t%dx%d\n'%(tema,k,t,lic,w,h)); print(tema,k,t,lic,w,h)
    except Exception as e: print('fallo',t,e)
    time.sleep(1.5)

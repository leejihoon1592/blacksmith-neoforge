const fs = require('node:fs')
const root = 'src/main/resources/assets/blacksmith/'
const write = (path, value) => fs.writeFileSync(root + path, value)
const json = (path, obj) => write(path+'.json',JSON.stringify(obj,null,2)+'\n')

// Cross-section from underside to lip and back down the inside.
const profile = [[.29,0],[.315,.035],[.411,.55],[.456,.91],[.45,.94],[.382,.94],[.378,.91],[.335,.56],[.252,.12]]
function model(id, material, section='full') {
    const quarter = section==='quarter', half = ['left','right'].includes(section)
    const [start,end] = {quarter:[12,18],left:[6,18],right:[-6,6],full:[0,24]}[section]
    const origin = quarter ? 1 : .5
    const vertices = new Map(), faces = []
    function point(i,[r,h]) {
        const a = i*Math.PI/12, radius = r*(quarter?2:1)
        const xyz = [origin+radius*Math.cos(a),h,origin+radius*Math.sin(a)]
            .map(v=>Number(v.toFixed(6))).join(' ')
        if (!vertices.has(xyz)) vertices.set(xyz,vertices.size+1)
        return vertices.get(xyz)
    }
    function face(...v) {faces.push('f '+v.map((p,i)=>p+'/'+(i+1)).join(' '))}
    const bottom = point(0,[0,0]), floor = point(0,[0,.12])
    const ring = i => profile.map(pair=>point(i,pair))
    for(let i=start;i<end;i++){
        const a=ring(i), b=ring(i+1)
        faces.push('usemtl body')
        face(bottom,a[0],b[0])
        for(let j=0;j<a.length-1;j++){
            if(j===4) faces.push('usemtl lip')
            if(j===5) faces.push('usemtl inside')
            face(a[j],a[j+1],b[j+1],b[j])
        }
        face(floor,b.at(-1),a.at(-1))
    }
    if(half){
        faces.push('usemtl lip')
        for(const i of [start,end]){
            const a=ring(i)
            const cut=(...v)=>face(...(i===start?v.reverse():v))
            cut(bottom,a[0],a[8],floor)
            cut(a[0],a[1],a[8])
            cut(a[1],a[2],a[7],a[8])
            cut(a[2],a[3],a[6],a[7])
            cut(a[3],a[4],a[5],a[6])
        }
    }
    const file = 'models/block/'+id
    write(file+'.obj',['mtllib '+id+'.mtl','o crucible','vt 0.45 0.45','vt 0.55 0.45','vt 0.55 0.55','vt 0.45 0.55',
        ...Array.from(vertices.keys(),s=>'v '+s),...faces,''].join('\n'))
    const tex = 'minecraft:block/'+material
    write(file+'.mtl',Object.entries({body:.89,lip:1,inside:.54}).map(([name,k])=>
        'newmtl '+name+'\nKd '+[k,k,k].join(' ')+'\nmap_Kd '+tex+'\n').join('\n'))
    json(file,{parent:'minecraft:block/block',loader:'neoforge:obj',model:'blacksmith:'+file+'.obj',
        flip_v:true,automatic_culling:false,emissive_ambient:false,textures:{particle:tex}})
    if(!quarter)json('models/item/'+id,{parent:'blacksmith:block/'+id,display:{gui:{
        rotation:[28,half?(section==='left'? -38:38):30,0],
        translation:[half?(section==='left'?2:-2):0,0,0],scale:[.83,.83,.83]}}})
}
for(const [id,material,large] of [
    ['smelting_crucible','gray_concrete',false],['smelting_crucible_dough','white_terracotta',false],
    ['nether_crucible_dough','terracotta',true],['nether_smelting_crucible','gray_terracotta',true]
]){
    model(id,material)
    let variants={'':{model:'blacksmith:block/'+id}}
    if(large){
        model(id+'_quarter',material,'quarter')
        variants=Object.fromEntries([0,90,270,180].map((y,i)=>['part='+i,{model:'blacksmith:block/'+id+'_quarter',y}]))
    }
    json('blockstates/'+id,{variants})
}
for(const side of ['left','right'])model('nether_crucible_'+side,'terracotta',side)

const alloy = 'alloy_furnace_crucible'
const dough = alloy+'_dough'
const ns = name => 'blacksmith:'+name
const data = (path,obj) => json('../../data/blacksmith/'+path,obj)
const ingredient = name => ({item:ns(name)})
const brick = ingredient('nether_refractory_brick_dough')
function recipe(id,pattern,key) {
    data('recipe/'+id,{type:'blacksmith:crucible_half',pattern,key,result:{id:ns(id),count:1}})
}
const parts = {wall:['D','D','D'],left:['D  ','D  ',' DD'],right:['  D','  D','DD '],base:['DDD']}
for(const [part,pattern] of Object.entries(parts)){
    const id=alloy+'_'+part
    recipe(id,pattern,{D:brick})
    if(part==='left'||part==='right') model(id,'terracotta',part)
    else {
        const wall=part==='wall'
        json('models/item/'+id,{parent:'minecraft:block/block',textures:{clay:'minecraft:block/terracotta'},
            elements:[{from:wall?[2,1,6]:[1,5,1],to:wall?[14,15,10]:[15,8,15],
            faces:Object.fromEntries(['up','down','north','south','east','west'].map(d=>[d,{texture:'#clay'}]))}]})
    }
}
recipe(dough,['W W','L R',' B '],{W:ingredient(alloy+'_wall'),L:ingredient(alloy+'_left'),
    R:ingredient(alloy+'_right'),B:ingredient(alloy+'_base')})

// Split the continuous bowl at voxel boundaries so every chunk draws only its own section.
function clip(poly,axis,limit,sign){
    const out=[]
    for(let i=0;i<poly.length;i++){
        const a=poly[i],b=poly[(i+1)%poly.length]
        const da=(a[axis]-limit)*sign, db=(b[axis]-limit)*sign
        if(da>=0)out.push(a)
        if(da*db<0)out.push(a.map((x,k)=>x+(b[k]-x)*da/(da-db)))
    }
    return out
}
for(const [id,material] of [[dough,'terracotta'],[alloy,'black_terracotta']]){
    model(id,material)
    const file='models/block/'+id
    const lines=fs.readFileSync(root+file+'.obj','utf8').split('\n')
    const points=lines.filter(l=>l.startsWith('v ')).map(l=>l.slice(2).split(' ').map((x,k)=>Number(x)*(k===1?2:3)))
    const variants={}
    for(let i=0;i<18;i++){
        const origin=[i%3,Math.floor(i/9),Math.floor(i/3)%3]
        const verts=new Map(), faces=[]
        let materialName,previous
        for(const line of lines){
            if(line.startsWith('usemtl '))materialName=line
            if(!line.startsWith('f '))continue
            let poly=line.slice(2).split(' ').map(v=>points[parseInt(v)-1].map((x,k)=>x-origin[k]))
            for(let k=0;k<3;k++)poly=clip(clip(poly,k,0,1),k,1,-1)
            const ids=[...new Set(poly.map(p=>{
                const v='v '+p.map(x=>+x.toFixed(6)).join(' ')
                if(!verts.has(v))verts.set(v,verts.size+1)
                return verts.get(v)
            }))]
            if(ids.length<3)continue
            if(previous!==materialName)faces.push(previous=materialName)
            for(let j=1;j<ids.length-1;j++)faces.push('f '+ids[0]+'/1 '+ids[j]+'/2 '+ids[j+1]+'/3')
        }
        const name=file+'_'+i
        variants['part='+i]={model:ns('block/'+id+'_'+i)}
        if(!faces.length){json(name,{textures:{particle:'minecraft:block/'+material}});continue}
        write(name+'.obj',['mtllib '+id+'.mtl','o bowl','vt 0.45 0.45','vt 0.55 0.45','vt 0.55 0.55',...verts.keys(),...faces,''].join('\n'))
        json(name,{...JSON.parse(fs.readFileSync(root+file+'.json')),model:ns(name+'.obj')})
    }
    json('blockstates/'+id,{variants})
    data('loot_table/blocks/'+id,JSON.parse(fs.readFileSync(root+'../../data/blacksmith/loot_table/blocks/nether_crucible_dough.json','utf8').replaceAll('nether_crucible_dough',id)))
}

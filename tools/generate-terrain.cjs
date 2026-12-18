// Run with node tools/generate-terrain.cjs. Coordinates and UVs use sixteenths.
const fs = require('node:fs'), path = require('node:path');
const root = path.join(__dirname, '../src/main/resources');
const assets = 'assets/blacksmith/', data = 'data/blacksmith/';
function write(name, json) {
    // Only grid boundaries can be culled by the neighboring block.
    for (const {from,to,faces} of json.elements ?? []) {
        for (const [axis,low,high] of [[0,'west','east'],[1,'down','up'],[2,'north','south']]) {
            if (from[axis]===0 && faces[low]) faces[low].cullface=low;
            if (to[axis]===16 && faces[high]) faces[high].cullface=high;
        }
    }
    const file = path.join(root, name + '.json');
    fs.mkdirSync(path.dirname(file), {recursive:true});
    fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
}
const surfaces = ['dirt','grass','podzol','mycelium','path'];
const logs = ['oak','spruce','birch','jungle','acacia','dark_oak','cherry','mangrove'];
const slab = [], stairs = {};
const model = name => 'blacksmith:block/' + name;
const tex = name => 'minecraft:block/' + name;
const directions = [['east',1,0],['south',0,1],['west',-1,0],['north',0,-1]];

function terrain(surface, name, column) {
    const grass = surface === 'grass', dirt = surface === 'dirt';
    const base = grass ? 'grass_block' : surface === 'path' ? 'dirt_path' : surface;
    const textures = {bottom:tex('dirt'), top:tex(dirt ? 'dirt' : base+'_top'),
        side:tex(dirt ? 'dirt' : base+'_side'), particle:'#bottom'};
    if (grass) textures.overlay = tex('grass_block_side_overlay');
    const elements = [];
    for (let i=0; i<2; i++) for (let j=0; j<2; j++) {
        const x=i*8, z=j*8, [lo,hi]=column(i,j);
        const top=hi-(surface==='path'?1:0);
        const faces = {
            up:{texture:'#top',uv:[x,z,x+8,z+8],...(grass?{tintindex:0}:{})},
            down:{texture:'#bottom',uv:[x,8-z,x+8,16-z]}
        };
        elements.push({from:[x,lo,z],to:[x+8,top,z+8],faces});
        for (const [dir,dx,dz] of directions) {
            const a=i+dx,b=j+dz;
            const outside=a<0||a>1||b<0||b>1;
            let bottom=lo, end=top;
            if (!outside) {
                const [otherLo,otherHi]=column(a,b);
                if (hi>otherHi) bottom=otherHi-(surface==='path'?1:0);
                else if (lo<otherLo) end=otherLo;
                else continue;
            }
            const u={east:8-z,west:z,north:8-x,south:x}[dir];
            // Vanilla dirt_path_side has a transparent first row. Anchor UVs before lowering the surface.
            const uv=[u,hi-end,u+8,hi-bottom];
            const side={from:[x,bottom,z],to:[x+8,end,z+8]};
            elements.push({...side,faces:{[dir]:{texture:'#side',uv}}});
            if (grass) elements.push({...side,faces:{[dir]:{texture:'#overlay',uv,tintindex:0}}});
        }
    }
    write(assets+'models/block/'+name,{parent:'minecraft:block/block',textures,elements,...(grass?{render_type:'minecraft:cutout_mipped'}:{})});
}
for (const surface of surfaces) {
    for (const type of ['bottom','top','double']) {
        const name = 'dirt_slab_'+surface+'_'+type;
        terrain(surface,name,()=>[type==='top'?8:0,type==='bottom'?8:16]);
        slab.push({when:{surface,type},apply:{model:model(name)}});
    }
    for (const half of ['bottom','top']) for (const shape of ['straight','inner_right','inner_left','outer_right','outer_left']) {
        // Left turns are the right-turn geometry rotated a quarter turn north.
        const family=shape.split('_')[0], left=shape.endsWith('_left');
        const name='dirt_stairs_'+surface+'_'+half+'_'+family;
        if (!left) terrain(surface,name,(x,z)=>{
            const filled=family==='straight'?x:family==='inner'?x||z:x&&z;
            return half==='bottom'?[0,filled?16:8]:[filled?0:8,16];
        });
        directions.forEach(([facing],index)=>{
            const y=((index+(left?3:0))%4)*90;
            stairs['facing='+facing+',half='+half+',shape='+shape+',surface='+surface]={model:model(name),...(y?{y}:{})};
        });
    }
}
for (const root of logs) {
    const name='dirt_slab_root_'+root;
    const faces={up:{texture:'#end'}};
    for(const [dir] of directions) faces[dir]={texture:'#side',uv:[0,8,16,16]};
    write(assets+'models/block/'+name,{parent:'minecraft:block/block',
        textures:{side:tex(root+'_log'),end:tex(root+'_log_top'),particle:'#side'},
        elements:[{from:[0,8,0],to:[16,16,16],faces}]});
    slab.push({when:{type:'bottom',root},apply:{model:model(name)}});
}
write(assets+'blockstates/dirt_slab',{multipart:slab});
write(assets+'blockstates/dirt_stairs',{variants:stairs});
for (const id of ['dirt_slab','dirt_stairs']) {
    const isSlab=id==='dirt_slab', item='blacksmith:'+id;
    write(assets+'models/item/'+id,{parent:model(id+'_dirt_bottom'+(isSlab?'':'_straight'))});
    write(data+'recipe/'+id,{type:'minecraft:crafting_shaped',category:'building',
        key:{'#':{item:'minecraft:dirt'}},pattern:isSlab?['###']:['#  ','## ','###'],
        result:{id:item,count:isSlab?6:4}});
    const functions=isSlab?[{function:'minecraft:set_count',count:2,conditions:[
        {condition:'minecraft:block_state_property',block:item,properties:{type:'double'}}]}]:[];
    functions.push({function:'minecraft:explosion_decay'});
    write(data+'loot_table/blocks/'+id,{type:'minecraft:block',pools:[
        {rolls:1,entries:[{type:'minecraft:item',name:item,functions}]}]});
}
write('data/minecraft/tags/block/mineable/shovel',{replace:false,values:['blacksmith:dirt_slab','blacksmith:dirt_stairs']});
for (const lang of ['en_us','ko_kr']) {
    const file=path.join(root,assets+'lang/'+lang+'.json');
    let text=fs.readFileSync(file,'utf8');
    if (JSON.parse(text)['block.blacksmith.dirt_slab']) continue;
    const korean=lang==='ko_kr', nl=text.includes('\r\n')?'\r\n':'\n';
    const lines=['  "block.blacksmith.dirt_slab": "'+(korean?'\ud759 \ubc18 \ube14\ub85d':'Dirt Slab')+'",',
        '  "block.blacksmith.dirt_stairs": "'+(korean?'\ud759 \uacc4\ub2e8':'Dirt Stairs')+'"'];
    fs.writeFileSync(file,text.replace(/\s*}\s*$/,','+nl+lines.join(nl)+nl+'}'+nl));
}

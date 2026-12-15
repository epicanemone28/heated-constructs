let {Jimp} = require("jimp");
let fs = require("fs");
const path = require("path");


console.log("started!");

let simpleNamed = (p,n,regName) => p+"v/"+n+"_"+regName

async function createAssets(srcPath,destinationPath,regionDefs){

    fs.mkdirSync(path.join(destinationPath,"v"),{recursive:true})

    let files = fs.readdirSync(srcPath);
    console.log(files);
    
    for(let file of files){
    
        let filepath = path.join(srcPath,file);
        let relativePath = path.relative(srcPath,filepath);
        let rel = path.parse(relativePath);
        let img = await Jimp.read(filepath);

        for(let regName in regionDefs){
            let d = regionDefs[regName];
            let outputDir = path.join(destinationPath,d.path(rel.dir,rel.name,regName)+".png");
            let [rl,ru] = d.range;
            img.clone().crop({
                x:0,y:rl*16,
                w:16,h:(ru-rl+1)*16
            }).write(outputDir);
            
            if(ru-rl > 0) fs.writeFileSync(outputDir+".mcmeta",JSON.stringify({
                animation: {
                    frametime: 120,
                    interpolate: true
                }
            }));

        }
    }
}

createAssets("./input/scarmetal/","../textures/block/heated/",{
    frozen: {path:simpleNamed,range:[0,0]},
    chilled: {path:simpleNamed,range:[1,1]},
    unheated: {path:(p,n)=>p+n,range:[2,2]},
    heated: {path:simpleNamed,range:[3,4]},
    smoldering: {path:simpleNamed,range:[4,5]},
    glowing: {path:simpleNamed,range:[6,6]}
});
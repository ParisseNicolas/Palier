const ins=['{"a":1,"b":[1,2.5,-0,1e21,1e-7,123456789012345680000,0.1,1.5e300],"c":"é\\u00e9\\n\\t\\"\\\\/\\u0001\\u007f 😀 \\ud83d","d":null,"e":true,"f":{},"g":[],"h":{"x":{"y":[[]]}}}',
' [ 1 , 2 ] ','{"k":"\\u2028\\u2029"}','-0','0.000001','1E3','123.456e-2','{"z":-1.25e+2}','"a\\/b"','[1,2,]','{"a":1,}','01','1.','.5','"\\x"','{"a" 1}','nul','[1 2]'];
const out=ins.map(i=>{let o;try{o=JSON.stringify(JSON.parse(i))}catch(e){o='ERREUR'};return [i,o]});
console.log(JSON.stringify(out));

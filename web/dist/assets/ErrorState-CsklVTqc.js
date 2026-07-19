import{d as f,i as k,o,c as s,b as a,e as t,a as m,t as p,p as n,f as c}from"./index-BImhklU3.js";import{c as i,_ as u}from"./_plugin-vue_export-helper-CLICJWd4.js";import{A as h}from"./arrow-left-D_VUHkSa.js";/**
 * @license lucide-vue-next v0.408.0 - ISC
 *
 * This source code is licensed under the ISC license.
 * See the LICENSE file in the root directory of this source tree.
 */const v=i("CircleAlertIcon",[["circle",{cx:"12",cy:"12",r:"10",key:"1mglay"}],["line",{x1:"12",x2:"12",y1:"8",y2:"12",key:"1pkeuh"}],["line",{x1:"12",x2:"12.01",y1:"16",y2:"16",key:"4dfq90"}]]);/**
 * @license lucide-vue-next v0.408.0 - ISC
 *
 * This source code is licensed under the ISC license.
 * See the LICENSE file in the root directory of this source tree.
 */const w=i("RefreshCwIcon",[["path",{d:"M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8",key:"v9h5vc"}],["path",{d:"M21 3v5h-5",key:"1q7to0"}],["path",{d:"M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16",key:"3uifl3"}],["path",{d:"M8 16H3v5",key:"1cv678"}]]),x={class:"error-state"},b={class:"error-text"},B=f({__name:"ErrorState",props:{message:{default:"Something went wrong."},showRetry:{type:Boolean,default:!1},showBack:{type:Boolean,default:!1}},emits:["retry"],setup(r){const l=k();return(y,e)=>(o(),s("div",x,[a(t(v),{size:36,class:"error-icon"}),m("p",b,p(r.message),1),r.showRetry?(o(),s("button",{key:0,class:"btn btn-secondary",onClick:e[0]||(e[0]=d=>y.$emit("retry"))},[a(t(w),{size:14}),e[2]||(e[2]=n(" Retry ",-1))])):c("",!0),r.showBack?(o(),s("button",{key:1,class:"btn btn-secondary",onClick:e[1]||(e[1]=d=>t(l).back())},[a(t(h),{size:14}),e[3]||(e[3]=n(" Back ",-1))])):c("",!0)]))}}),A=u(B,[["__scopeId","data-v-450c8ef3"]]);export{A as E};

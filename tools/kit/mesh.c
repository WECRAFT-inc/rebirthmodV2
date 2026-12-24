// Occlusion ambiante par sommet et rendu de contrôle (z-buffer). gcc -O3 -march=native -fopenmp -shared -fPIC mesh.c -o mesh.so -lm
#include <math.h>
#include <stdlib.h>
#include <string.h>
typedef struct { float p[4][3], uv[4][2], n[3], c[4][3]; float glow, alpha; } Q;   // 12+8+3+12+2 = 37 flottants
static inline float dot(const float*a,const float*b){return a[0]*b[0]+a[1]*b[1]+a[2]*b[2];}
static int tri(const float*o,const float*d,const float*a,const float*b,const float*c,float tmax){
  float e1[3]={b[0]-a[0],b[1]-a[1],b[2]-a[2]},e2[3]={c[0]-a[0],c[1]-a[1],c[2]-a[2]};
  float p[3]={d[1]*e2[2]-d[2]*e2[1],d[2]*e2[0]-d[0]*e2[2],d[0]*e2[1]-d[1]*e2[0]};
  float det=dot(e1,p); if(fabsf(det)<1e-7f)return 0; float inv=1/det; float t[3]={o[0]-a[0],o[1]-a[1],o[2]-a[2]};
  float u=dot(t,p)*inv; if(u<0||u>1)return 0; float q[3]={t[1]*e1[2]-t[2]*e1[1],t[2]*e1[0]-t[0]*e1[2],t[0]*e1[1]-t[1]*e1[0]};
  float v=dot(d,q)*inv; if(v<0||u+v>1)return 0; float r=dot(e2,q)*inv; return r>0.02f&&r<tmax;
}
// Grille uniforme
#define G 48
void ao(Q*q,int n,float R,float floor_y,float*out){   // out[n*4] : 0 (bouché) .. 1 (dégagé)
  float lo[3]={1e9,1e9,1e9},hi[3]={-1e9,-1e9,-1e9};
  for(int i=0;i<n;i++)for(int k=0;k<4;k++)for(int a=0;a<3;a++){if(q[i].p[k][a]<lo[a])lo[a]=q[i].p[k][a];if(q[i].p[k][a]>hi[a])hi[a]=q[i].p[k][a];}
  float cs[3];for(int a=0;a<3;a++){lo[a]-=.1f;hi[a]+=.1f;cs[a]=(hi[a]-lo[a])/G;}
  int*cnt=calloc(G*G*G+1,sizeof(int)); 
  #define EACH(body) for(int i=0;i<n;i++){ if(q[i].alpha<.99f)continue; int a0[3],a1[3]; for(int a=0;a<3;a++){float m=1e9,M=-1e9;for(int k=0;k<4;k++){if(q[i].p[k][a]<m)m=q[i].p[k][a];if(q[i].p[k][a]>M)M=q[i].p[k][a];} a0[a]=(int)((m-lo[a])/cs[a]);a1[a]=(int)((M-lo[a])/cs[a]);if(a0[a]<0)a0[a]=0;if(a1[a]>=G)a1[a]=G-1;} for(int x=a0[0];x<=a1[0];x++)for(int y=a0[1];y<=a1[1];y++)for(int z=a0[2];z<=a1[2];z++){int id=(x*G+y)*G+z;body} }
  EACH(cnt[id+1]++;) for(int i=0;i<G*G*G;i++)cnt[i+1]+=cnt[i];
  int*lst=malloc(sizeof(int)*(cnt[G*G*G]+1)),*pos=malloc(sizeof(int)*G*G*G);memcpy(pos,cnt,sizeof(int)*G*G*G);
  EACH(lst[pos[id]++]=i;)
  enum{S=40}; float dir[S][3]; for(int s=0;s<S;s++){float z=(s+.5f)/S,ph=s*2.399963f,r=sqrtf(1-z*z);dir[s][0]=r*cosf(ph);dir[s][1]=r*sinf(ph);dir[s][2]=z;}
  #pragma omp parallel for schedule(dynamic,64)
  for(int i=0;i<n;i++)for(int k=0;k<4;k++){
    float*N=q[i].n; float T[3]={fabsf(N[0])<.9f?1:0,fabsf(N[0])<.9f?0:1,0}; float d=dot(T,N);for(int a=0;a<3;a++)T[a]-=d*N[a]; float l=1/sqrtf(dot(T,T));for(int a=0;a<3;a++)T[a]*=l; float B[3]={N[1]*T[2]-N[2]*T[1],N[2]*T[0]-N[0]*T[2],N[0]*T[1]-N[1]*T[0]};
    float ce[3]={0,0,0};for(int m=0;m<4;m++)for(int a=0;a<3;a++)ce[a]+=q[i].p[m][a]*.25f;
    // grandes faces : deux points d'essai, on garde le plus dégagé (une ceinture au bord n'assombrit pas toute la tôle)
    float ex=0;for(int a=0;a<3;a++)ex+=(ce[a]-q[i].p[k][a])*(ce[a]-q[i].p[k][a]); int tries=ex>12.f?2:1; float best=0;
    for(int tr=0;tr<tries;tr++){
    float o[3];for(int a=0;a<3;a++)o[a]=q[i].p[k][a]+(ce[a]-q[i].p[k][a])*(tr?.42f:.12f)+N[a]*.06f;
    float hit=0,tot=0;
    for(int s=0;s<S;s++){float D[3];for(int a=0;a<3;a++)D[a]=dir[s][0]*T[a]+dir[s][1]*B[a]+dir[s][2]*N[a]; float w=dir[s][2]+.15f;tot+=w; int h=0; float dist=R;
      if(D[1]<0){float t=(floor_y-o[1])/D[1];if(t>0&&t<R){h=1;}}
      float step=cs[0]<cs[1]?cs[0]:cs[1];if(cs[2]<step)step=cs[2];step*=.7f; int last=-1;
      for(float t=0;t<=R&&!h;t+=step){int c[3],ok=1;for(int a=0;a<3;a++){c[a]=(int)((o[a]+D[a]*t-lo[a])/cs[a]);if(c[a]<0||c[a]>=G)ok=0;}if(!ok)break;int id=(c[0]*G+c[1])*G+c[2];if(id==last)continue;last=id;
        for(int e=cnt[id];e<cnt[id+1];e++){int j=lst[e];if(j==i)continue;if(tri(o,D,q[j].p[0],q[j].p[1],q[j].p[2],R)||tri(o,D,q[j].p[0],q[j].p[2],q[j].p[3],R)){h=1;break;}}}
      if(h)hit+=w;}
    float v=1-hit/tot; if(tr)v=best+(v-best)*.75f; if(v>best)best=v;}
    out[i*4+k]=best;}
  free(cnt);free(lst);free(pos);
}
// Occlusion en des points quelconques (un par texel). own[i] : face d'origine du quadrilatère i, who[j] : face du point j.
void ao_pts(Q*q,int n,int*own,float*X,float*NN,int*who,int m,float R,float floor_y,float*out){
  float lo[3]={1e9,1e9,1e9},hi[3]={-1e9,-1e9,-1e9};
  for(int i=0;i<n;i++)for(int k=0;k<4;k++)for(int a=0;a<3;a++){if(q[i].p[k][a]<lo[a])lo[a]=q[i].p[k][a];if(q[i].p[k][a]>hi[a])hi[a]=q[i].p[k][a];}
  float cs[3];for(int a=0;a<3;a++){lo[a]-=.1f;hi[a]+=.1f;cs[a]=(hi[a]-lo[a])/G;}
  int*cnt=calloc(G*G*G+1,sizeof(int));
  EACH(cnt[id+1]++;) for(int i=0;i<G*G*G;i++)cnt[i+1]+=cnt[i];
  int*lst=malloc(sizeof(int)*(cnt[G*G*G]+1)),*pos=malloc(sizeof(int)*G*G*G);memcpy(pos,cnt,sizeof(int)*G*G*G);
  EACH(lst[pos[id]++]=i;)
  enum{S2=22}; float dir[S2][3]; for(int s=0;s<S2;s++){float z=(s+.5f)/S2,ph=s*2.399963f,r=sqrtf(1-z*z);dir[s][0]=r*cosf(ph);dir[s][1]=r*sinf(ph);dir[s][2]=z;}
  float step=cs[0]<cs[1]?cs[0]:cs[1];if(cs[2]<step)step=cs[2];step*=.8f; if(step<.12f)step=.12f;
  #pragma omp parallel for schedule(dynamic,256)
  for(int j0=0;j0<m;j0++){
    float*N=NN+j0*3; float T[3]={fabsf(N[0])<.9f?1:0,fabsf(N[0])<.9f?0:1,0}; float d=dot(T,N);for(int a=0;a<3;a++)T[a]-=d*N[a]; float l=1/sqrtf(dot(T,T));for(int a=0;a<3;a++)T[a]*=l; float B[3]={N[1]*T[2]-N[2]*T[1],N[2]*T[0]-N[0]*T[2],N[0]*T[1]-N[1]*T[0]};
    float o[3];for(int a=0;a<3;a++)o[a]=X[j0*3+a]+N[a]*.05f; float hit=0,tot=0;
    for(int s=0;s<S2;s++){float D[3];for(int a=0;a<3;a++)D[a]=dir[s][0]*T[a]+dir[s][1]*B[a]+dir[s][2]*N[a]; float w=dir[s][2]+.15f;tot+=w; int h=0;
      if(D[1]<0){float t=(floor_y-o[1])/D[1];if(t>0&&t<R)h=1;}
      int last=-1;
      for(float t=0;t<=R&&!h;t+=step){int c[3],ok=1;for(int a=0;a<3;a++){c[a]=(int)((o[a]+D[a]*t-lo[a])/cs[a]);if(c[a]<0||c[a]>=G)ok=0;}if(!ok)break;int id=(c[0]*G+c[1])*G+c[2];if(id==last)continue;last=id;
        for(int e=cnt[id];e<cnt[id+1];e++){int j=lst[e];if(own[j]==who[j0])continue;if(tri(o,D,q[j].p[0],q[j].p[1],q[j].p[2],R)||tri(o,D,q[j].p[0],q[j].p[2],q[j].p[3],R)){h=1;break;}}}
      if(h)hit+=w;}
    out[j0]=1-hit/tot;}
  free(cnt);free(lst);free(pos);
}
// Rendu : caméra orthographique ou perspective, texels nets, ombrage façon Minecraft. img : W*H*3 flottants, z : W*H
void raster(Q*q,int n,const float*tex,int tw,int th,const float*R,const float*U,const float*F,const float*ctr,float sc,float persp,int W,int H,float*img,float*zb,int entity){
 for(int pass=0;pass<2;pass++)for(int i=0;i<n;i++){ int gl=q[i].alpha<.99f; if(gl!=pass)continue;
  float X[4],Y[4],Z[4],w[4]; float mid[3]={0,0,0};
  for(int k=0;k<4;k++){float v[3];for(int a=0;a<3;a++){v[a]=q[i].p[k][a]-ctr[a];mid[a]+=v[a]*.25f;}float z=dot(v,F);float s=persp>0?persp/(persp+z):1;w[k]=s;X[k]=W*.5f+dot(v,R)*sc*s;Y[k]=H*.5f-dot(v,U)*sc*s;Z[k]=z;}
  float vd[3];for(int a=0;a<3;a++)vd[a]=persp>0?mid[a]+F[a]*persp:F[a]; if(dot(q[i].n,vd)>=0&&!gl)continue;
  float s; float*N=q[i].n;
  if(entity){float a=fmaxf(0,N[0]*.16f+N[1]*.808f+N[2]*-.566f),b=fmaxf(0,N[0]*-.16f+N[1]*.808f+N[2]*.566f);s=fminf(1,(a+b)*.6f+.4f);}
  else {s=N[0]*N[0]*.6f+N[2]*N[2]*.8f+N[1]*N[1]*(N[1]>0?1:.5f);}
  if(q[i].glow>0)s=1;
  int id[2][3]={{0,1,2},{0,2,3}};
  for(int t=0;t<2;t++){int a=id[t][0],b=id[t][1],c=id[t][2];float det=(X[b]-X[a])*(Y[c]-Y[a])-(X[c]-X[a])*(Y[b]-Y[a]);if(fabsf(det)<1e-6f)continue;
   int x0=(int)floorf(fminf(X[a],fminf(X[b],X[c]))),x1=(int)ceilf(fmaxf(X[a],fmaxf(X[b],X[c]))),y0=(int)floorf(fminf(Y[a],fminf(Y[b],Y[c]))),y1=(int)ceilf(fmaxf(Y[a],fmaxf(Y[b],Y[c])));
   if(x0<0)x0=0;if(y0<0)y0=0;if(x1>=W)x1=W-1;if(y1>=H)y1=H-1;
   for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){float px=x+.5f,py=y+.5f;float l1=((px-X[a])*(Y[c]-Y[a])-(X[c]-X[a])*(py-Y[a]))/det,l2=((X[b]-X[a])*(py-Y[a])-(px-X[a])*(Y[b]-Y[a]))/det,l0=1-l1-l2;if(l0<-1e-4f||l1<-1e-4f||l2<-1e-4f)continue;
    float iw=l0*w[a]+l1*w[b]+l2*w[c];float m0=l0*w[a]/iw,m1=l1*w[b]/iw,m2=l2*w[c]/iw;float z=m0*Z[a]+m1*Z[b]+m2*Z[c];float*pz=&zb[y*W+x];if(z>=*pz)continue;
    float u=m0*q[i].uv[a][0]+m1*q[i].uv[b][0]+m2*q[i].uv[c][0],v=m0*q[i].uv[a][1]+m1*q[i].uv[b][1]+m2*q[i].uv[c][1];int tx=(int)(u*tw),ty=(int)(v*th);if(tx<0)tx=0;if(ty<0)ty=0;if(tx>=tw)tx=tw-1;if(ty>=th)ty=th-1;const float*T=&tex[(ty*tw+tx)*4];if(T[3]<.1f)continue;
    float al=q[i].alpha*T[3]; if(!gl){*pz=z;al=1;}
    float*o=&img[(y*W+x)*3];for(int h=0;h<3;h++){float cc=m0*q[i].c[a][h]+m1*q[i].c[b][h]+m2*q[i].c[c][h];o[h]=o[h]*(1-al)+T[h]*cc*s*al;}
   }}}
}

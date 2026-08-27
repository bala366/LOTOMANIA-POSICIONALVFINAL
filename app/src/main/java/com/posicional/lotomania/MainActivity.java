package com.posicional.lotomania;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.view.*;
import android.widget.*;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private static final int PICK_TXT=2001, CREATE_PDF=2002;
    private TextView status, output;
    private ProgressBar progress;
    private Button importBtn, analyzeBtn, pdfBtn;
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private List<Draw> history=new ArrayList<>();
    private AnalysisResult result;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        try { buildUi(); }
        catch(Throwable t){
            TextView v=new TextView(this);
            v.setPadding(30,30,30,30);
            v.setText("Falha ao iniciar:\n"+t);
            setContentView(v);
        }
    }

    private void buildUi(){
        ScrollView scroll=new ScrollView(this);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24,24,24,40);
        root.setBackgroundColor(Color.rgb(252,252,252));
        scroll.addView(root);

        TextView header=new TextView(this);
        header.setText("☘  LOTOMANIA POSICIONAL\nP01 → P20");
        header.setTextColor(Color.WHITE);
        header.setTextSize(27);
        header.setGravity(Gravity.CENTER);
        header.setPadding(18,28,18,28);
        header.setBackgroundColor(Color.rgb(249,168,37));
        root.addView(header,new LinearLayout.LayoutParams(-1,-2));

        TextView sub=new TextView(this);
        sub.setText("História inteira • Pareto posicional • melhor encaixe • últimos 2 ciclos • engrossando o talo • arrasto sem reset • 00 = 100 internamente");
        sub.setTextSize(16);
        sub.setPadding(4,18,4,18);
        root.addView(sub);

        importBtn=button("IMPORTAR HISTÓRICO TXT");
        analyzeBtn=button("ANALISAR PRÓXIMA TENDÊNCIA");
        pdfBtn=button("GERAR PDF RESUMO");
        analyzeBtn.setEnabled(false);
        pdfBtn.setEnabled(false);
        root.addView(importBtn);
        root.addView(analyzeBtn);

        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgress(0);
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,18);
        pp.setMargins(0,18,0,8);
        root.addView(progress,pp);

        status=new TextView(this);
        status.setText("Aguardando histórico.");
        status.setTextSize(17);
        status.setPadding(0,8,0,12);
        root.addView(status);

        root.addView(pdfBtn);

        output=new TextView(this);
        output.setTextSize(15);
        output.setTextIsSelectable(true);
        output.setPadding(0,20,0,24);
        root.addView(output);

        importBtn.setOnClickListener(v->pickFile());
        analyzeBtn.setOnClickListener(v->analyze());
        pdfBtn.setOnClickListener(v->createPdfPicker());

        setContentView(scroll);
    }

    private Button button(String s){
        Button b=new Button(this);
        b.setText(s);
        b.setTextSize(17);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,8,0,8);
        b.setLayoutParams(p);
        return b;
    }

    private void pickFile(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/*");
        startActivityForResult(i,PICK_TXT);
    }

    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(res!=RESULT_OK||data==null||data.getData()==null)return;
        if(req==PICK_TXT)loadHistory(data.getData());
        else if(req==CREATE_PDF)writePdf(data.getData());
    }

    private void loadHistory(Uri uri){
        setBusy(true);
        status.setText("Lendo histórico...");
        progress.setProgress(3);
        executor.execute(()->{
            try{
                List<Draw> h=Parser.parse(getContentResolver().openInputStream(uri));
                if(h.size()<50)throw new Exception("Histórico insuficiente: "+h.size()+" concursos.");
                history=h;
                runOnUiThread(()->{
                    setBusy(false);
                    analyzeBtn.setEnabled(true);
                    progress.setProgress(100);
                    Draw last=history.get(history.size()-1);
                    status.setText("Histórico carregado: "+history.size()+" concursos.");
                    output.setText("Último concurso: "+last.contest+"\nResultado: "+fmt(last.nums));
                });
            }catch(Throwable t){runOnUiThread(()->fail(t));}
        });
    }

    private void analyze(){
        if(history.isEmpty())return;
        setBusy(true);
        result=null;
        output.setText("");
        executor.execute(()->{
            try{
                Engine e=new Engine(history,(pct,msg)->runOnUiThread(()->{
                    progress.setProgress(pct);
                    status.setText(msg);
                }));
                AnalysisResult r=e.run();
                result=r;
                runOnUiThread(()->{
                    setBusy(false);
                    pdfBtn.setEnabled(true);
                    progress.setProgress(100);
                    status.setText("Análise concluída.");
                    output.setText(r.summary());
                });
            }catch(Throwable t){runOnUiThread(()->fail(t));}
        });
    }

    private void createPdfPicker(){
        if(result==null)return;
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/pdf");
        i.putExtra(Intent.EXTRA_TITLE,"Lotomania_Posicional_V3.pdf");
        startActivityForResult(i,CREATE_PDF);
    }

    private void writePdf(Uri uri){
        try(OutputStream out=getContentResolver().openOutputStream(uri)){
            PdfDocument doc=new PdfDocument();
            PdfDocument.PageInfo pi=new PdfDocument.PageInfo.Builder(595,842,1).create();
            PdfDocument.Page page=doc.startPage(pi);
            Canvas c=page.getCanvas();
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);

            p.setColor(Color.rgb(249,168,37));
            p.setTextSize(22);
            p.setFakeBoldText(true);
            c.drawText("LOTOMANIA POSICIONAL — RELATÓRIO",28,40,p);

            p.setFakeBoldText(false);
            p.setColor(Color.DKGRAY);
            p.setTextSize(10);
            c.drawText("Laranja = jogo final de 50 | Vermelho = falha",28,58,p);

            Set<Integer> selected=new HashSet<>();
            for(int n:result.final50)selected.add(n);

            int sx=35,sy=90,dx=53,dy=34,r=13;
            for(int n=1;n<=100;n++){
                int visual=n==100?0:n;
                int idx=n-1,row=idx/10,col=idx%10;
                float x=sx+col*dx,y=sy+row*dy;
                p.setColor(selected.contains(n)?Color.rgb(245,124,0):Color.rgb(198,40,40));
                c.drawCircle(x,y,r,p);
                p.setColor(Color.WHITE);
                p.setTextSize(8.5f);
                p.setFakeBoldText(true);
                String s=String.format(Locale.US,"%02d",visual);
                c.drawText(s,x-p.measureText(s)/2,y+3,p);
            }

            p.setFakeBoldText(false);
            p.setColor(Color.BLACK);
            p.setTextSize(10);
            int y=450;
            for(String line:result.summary().split("\n")){
                if(y>810)break;
                c.drawText(line,28,y,p);
                y+=14;
            }

            doc.finishPage(page);
            doc.writeTo(out);
            doc.close();
            status.setText("PDF gerado com sucesso.");
        }catch(Throwable t){fail(t);}
    }

    private void setBusy(boolean busy){
        importBtn.setEnabled(!busy);
        analyzeBtn.setEnabled(!busy&&!history.isEmpty());
        if(busy){
            pdfBtn.setEnabled(false);
            progress.setProgress(0);
        }
    }

    private void fail(Throwable t){
        setBusy(false);
        status.setText("Erro: "+t.getMessage());
        new AlertDialog.Builder(this).setTitle("Erro").setMessage(String.valueOf(t)).setPositiveButton("OK",null).show();
    }

    static String fmt(int[] a){
        StringBuilder s=new StringBuilder();
        for(int n:a){
            if(s.length()>0)s.append(" ");
            int visual=n==100?0:n;
            s.append(String.format(Locale.US,"%02d",visual));
        }
        return s.toString();
    }
}

class Draw{
    int contest;
    int[] nums;
    Draw(int c,int[] n){contest=c;nums=n;}
}

class Parser{
    static List<Draw> parse(InputStream in)throws Exception{
        List<Draw> out=new ArrayList<>();
        BufferedReader br=new BufferedReader(new InputStreamReader(in));
        String line;
        int auto=1;

        while((line=br.readLine())!=null){
            String[] raw=line.trim().split("[^0-9]+");
            List<Integer> v=new ArrayList<>();
            for(String s:raw)if(!s.isEmpty())try{v.add(Integer.parseInt(s));}catch(Exception ignored){}
            if(v.size()<20)continue;

            int contest=v.size()>=21?v.get(0):auto;
            int start=v.size()>=21?1:0;
            if(v.size()-start<20)continue;

            int[] nums=new int[20];
            Set<Integer> seen=new HashSet<>();
            boolean ok=true;

            for(int i=0;i<20;i++){
                int n=v.get(start+i);
                if(n==0)n=100;
                if(n<1||n>100||seen.contains(n)){ok=false;break;}
                seen.add(n);
                nums[i]=n;
            }

            if(ok){
                Arrays.sort(nums);
                out.add(new Draw(contest,nums));
            }
            auto++;
        }

        out.sort(Comparator.comparingInt(d->d.contest));
        return out;
    }
}

interface ProgressCb{void update(int pct,String msg);}

class AnalysisResult{
    int[] trend1,trend2,last10,final50;
    double score1,score2;
    double[] centers;
    String[] labels;
    String cycles;

    String summary(){
        StringBuilder s=new StringBuilder();
        s.append("TENDÊNCIA 1 — 20 DEZENAS\n").append(MainActivity.fmt(trend1)).append("\n");
        s.append("Score: ").append(String.format(Locale.US,"%.2f",score1)).append("\n\n");
        s.append("TENDÊNCIA 2 — 20 DEZENAS\n").append(MainActivity.fmt(trend2)).append("\n");
        s.append("Score: ").append(String.format(Locale.US,"%.2f",score2)).append("\n");
        s.append("Sem repetir nenhuma dezena da Tendência 1.\n\n");
        s.append("10 MELHORES DO ÚLTIMO RESULTADO\n").append(MainActivity.fmt(last10)).append("\n\n");
        s.append("JOGO FINAL — 50 ÚNICAS\n").append(MainActivity.fmt(final50)).append("\n\n");
        s.append("P01→P20\n");
        for(int i=0;i<20;i++)s.append(String.format(Locale.US,"P%02d centro %.2f | %s\n",i+1,centers[i],labels[i]));
        s.append("\nCICLOS\n").append(cycles).append("\n\n");
        s.append("O histórico não é resetado: posição, Pareto, ciclo e talo continuam arrastando informação.");
        return s.toString();
    }
}

class BeamState{
    int[] nums=new int[20];
    int len=0,last=0;
    double score=0;

    BeamState copy(){
        BeamState b=new BeamState();
        b.len=len;b.last=last;b.score=score;
        System.arraycopy(nums,0,b.nums,0,len);
        return b;
    }
}

class Candidate{
    int[] nums;
    double score;
    Candidate(int[] n,double s){nums=n;score=s;}
}

class Engine{
    private final List<Draw> h;
    private final ProgressCb cb;
    private final int N;

    private final double[][] freq=new double[20][101];
    private final double[][] posScore=new double[20][101];
    private final double[] centers=new double[20];
    private final double[] recent=new double[101];
    private final double[] talo=new double[101];
    private final double[] cycleBonus=new double[101];

    Engine(List<Draw> h,ProgressCb cb){this.h=h;this.cb=cb;this.N=h.size();}

    AnalysisResult run(){
        cb.update(5,"Estudando P01→P20 na história inteira...");
        positions();

        cb.update(20,"Classificando Pareto e melhor encaixe...");
        pareto();

        cb.update(34,"Medindo arrasto sem reset...");
        recentAndTalo();

        cb.update(47,"Estudando os 2 últimos ciclos completos...");
        String cycles=cycles();

        cb.update(58,"Montando Tendência 1...");
        Candidate t1=beamSearch(Collections.emptySet(),1800,58,70);

        cb.update(71,"Montando Tendência 2 sem repetir T1...");
        Set<Integer> blocked=new HashSet<>();
        for(int n:t1.nums)blocked.add(n);
        Candidate t2=beamSearch(blocked,2200,71,83);

        cb.update(84,"Escolhendo 10 do último resultado...");
        int[] ten=lastTen();

        cb.update(91,"Fechando 50 dezenas únicas...");
        int[] final50=final50(t1.nums,t2.nums,ten);

        AnalysisResult r=new AnalysisResult();
        r.trend1=t1.nums;r.trend2=t2.nums;r.last10=ten;r.final50=final50;
        r.score1=t1.score;r.score2=t2.score;r.centers=centers;
        r.labels=labels(t1.nums);r.cycles=cycles;
        cb.update(100,"Análise concluída.");
        return r;
    }

    private void positions(){
        double[] den=new double[20];
        for(int k=0;k<N;k++){
            double w=.55+.45*(k+1.0)/N;
            int[] a=h.get(k).nums;
            for(int p=0;p<20;p++){
                freq[p][a[p]]+=w;
                centers[p]+=a[p]*w;
                den[p]+=w;
            }
        }
        for(int p=0;p<20;p++)centers[p]/=Math.max(1,den[p]);
    }

    private void pareto(){
        for(int p=0;p<20;p++){
            double max=1;
            for(int n=1;n<=100;n++)max=Math.max(max,freq[p][n]);
            for(int n=1;n<=100;n++){
                double f=100*freq[p][n]/max;
                double fit=Math.max(0,100-Math.abs(n-centers[p])*8);
                posScore[p][n]=.72*f+.28*fit;
            }
        }
    }

    private void recentAndTalo(){
        int w=Math.min(40,N),start=N-w;
        for(int k=start;k<N;k++){
            double weight=1+2.0*(k-start+1)/w;
            for(int n:h.get(k).nums)recent[n]+=weight;
        }

        int tw=Math.min(24,N),ts=N-tw,half=Math.max(1,tw/2);
        for(int n=1;n<=100;n++){
            double old=0,newv=0,weighted=0;
            for(int k=ts;k<N;k++){
                if(contains(h.get(k).nums,n)){
                    int rel=k-ts;
                    if(rel<half)old++;else newv++;
                    weighted+=1+2.0*(rel+1)/tw;
                }
            }
            talo[n]=weighted+Math.max(0,newv-old)*1.8;
        }
    }

    private String cycles(){
        List<int[]> completed=new ArrayList<>();
        Set<Integer> missing=fullSet();
        int start=0;

        for(int i=0;i<N;i++){
            for(int n:h.get(i).nums)missing.remove(n);
            if(missing.isEmpty()){
                completed.add(new int[]{start,i});
                start=i+1;
                missing=fullSet();
            }
        }

        StringBuilder text=new StringBuilder();
        double[] weights={1,.65};

        for(int cidx=0;cidx<2;cidx++){
            int idx=completed.size()-1-cidx;
            if(idx<0)break;
            int[] c=completed.get(idx);
            int[] f=new int[101];

            for(int k=c[0];k<=c[1];k++)for(int n:h.get(k).nums)f[n]++;

            Integer[] order=new Integer[100];
            for(int n=1;n<=100;n++)order[n-1]=n;
            Arrays.sort(order,(a,b)->Integer.compare(f[b],f[a]));

            for(int rank=0;rank<100;rank++){
                cycleBonus[order[rank]]+=weights[cidx]*(1-rank/100.0)*12;
            }

            text.append(cidx==0?"Último ciclo completo: ":"Penúltimo ciclo completo: ");
            text.append(h.get(c[0]).contest).append(" até ").append(h.get(c[1]).contest);
            text.append(" | ").append(c[1]-c[0]+1).append(" concursos\n");
        }
        return text.toString().trim();
    }

    private Candidate beamSearch(Set<Integer> blocked,int width,int pct0,int pct1){
        List<BeamState> beam=new ArrayList<>();
        beam.add(new BeamState());

        for(int p=0;p<20;p++){
            List<BeamState> next=new ArrayList<>();

            for(BeamState st:beam){
                int min=Math.max(1,st.last+1);
                int max=100-(19-p);

                List<Integer> pool=topPool(p,min,max,blocked,18);

                for(int n:pool){
                    BeamState b=st.copy();
                    b.nums[b.len++]=n;
                    b.last=n;

                    double local=posScore[p][n]+1.15*recent[n]+1.35*talo[n]+1.10*cycleBonus[n];

                    if(p>0){
                        int gap=n-b.nums[p-1];
                        if(gap>=2&&gap<=8)local+=6;
                        if(gap>14)local-=7;
                    }

                    b.score+=local;
                    next.add(b);
                }
            }

            next.sort((a,b)->Double.compare(b.score,a.score));
            if(next.size()>width)next=new ArrayList<>(next.subList(0,width));
            beam=next;

            int pct=pct0+(int)((pct1-pct0)*(p+1)/20.0);
            cb.update(pct,"Encaixando P"+String.format(Locale.US,"%02d",p+1)+" / P20...");
        }

        if(beam.isEmpty())throw new RuntimeException("Não foi possível formar a tendência.");
        BeamState best=beam.get(0);
        return new Candidate(Arrays.copyOf(best.nums,20),best.score/20.0);
    }

    private List<Integer> topPool(int p,int min,int max,Set<Integer> blocked,int limit){
        List<Integer> pool=new ArrayList<>();
        for(int n=min;n<=max;n++)if(!blocked.contains(n))pool.add(n);

        pool.sort((a,b)->Double.compare(globalPos(p,b),globalPos(p,a)));
        if(pool.size()>limit)return new ArrayList<>(pool.subList(0,limit));
        return pool;
    }

    private double globalPos(int p,int n){
        return posScore[p][n]+1.15*recent[n]+1.35*talo[n]+cycleBonus[n];
    }

    private int[] lastTen(){
        List<Integer> a=new ArrayList<>();
        for(int n:h.get(N-1).nums)a.add(n);
        a.sort((x,y)->Double.compare(repeatScore(y),repeatScore(x)));
        int[] out=new int[10];
        for(int i=0;i<10;i++)out[i]=a.get(i);
        Arrays.sort(out);
        return out;
    }

    private double repeatScore(int n){
        double best=0;
        for(int p=0;p<20;p++)best=Math.max(best,posScore[p][n]);
        return .45*best+1.5*recent[n]+1.7*talo[n]+cycleBonus[n];
    }

    private int[] final50(int[] a,int[] b,int[] ten){
        LinkedHashSet<Integer> s=new LinkedHashSet<>();
        for(int n:a)s.add(n);
        for(int n:b)s.add(n);
        for(int n:ten)s.add(n);

        if(s.size()<50){
            List<Integer> rest=new ArrayList<>();
            for(int n=1;n<=100;n++)if(!s.contains(n))rest.add(n);
            rest.sort((x,y)->Double.compare(global(y),global(x)));
            for(int n:rest){if(s.size()>=50)break;s.add(n);}
        }

        int[] out=new int[50];
        int i=0;
        for(int n:s){if(i>=50)break;out[i++]=n;}
        Arrays.sort(out);
        return out;
    }

    private double global(int n){
        double best=0;
        for(int p=0;p<20;p++)best=Math.max(best,posScore[p][n]);
        return best+1.2*recent[n]+1.4*talo[n]+cycleBonus[n];
    }

    private String[] labels(int[] trend){
        String[] z=new String[20];
        for(int p=0;p<20;p++){
            int n=trend[p];
            double d=Math.abs(n-centers[p]);
            if(d<=1.5&&talo[n]>=8)z[p]="ENCAIXE FORTE + TALO";
            else if(d<=3)z[p]="ENCAIXE FORTE";
            else if(talo[n]>=8)z[p]="TALO ARRASTANDO";
            else z[p]="FAIXA POSICIONAL";
        }
        return z;
    }

    private static boolean contains(int[] a,int n){for(int x:a)if(x==n)return true;return false;}

    private static Set<Integer> fullSet(){
        Set<Integer> s=new HashSet<>();
        for(int n=1;n<=100;n++)s.add(n);
        return s;
    }
}

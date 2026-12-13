package io.github.kvinterplay333.yaris;
import javax.sound.sampled.*;
import java.nio.file.*;
import java.util.*;
import java.io.*;
public final class TrackAnalyzer {
    private TrackAnalyzer(){}
    public record Stats(float bpm,float bass90,float bassMedian,float confidence,int seconds){}
    public record Result(Stats stats,TrackPreset preset,boolean calibrated){}
    private static float clamp(double v,double lo,double hi){return (float)Math.max(lo,Math.min(hi,v));}
    public static Stats analyze(Path file) throws Exception {
        try(var in=AudioEngine.open(file)){
            var src=in.getFormat();
            float rate=src.getSampleRate();int channels=src.getChannels();
            if(rate<8000||rate>192000||channels<1||channels>8)throw new IOException("Unsupported audio format");
            var fmt=new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,rate,16,channels,channels*2,rate,false);
            try(var pcm=AudioEngine.decode(file,fmt,in)){
                int frame=fmt.getFrameSize(), hop=Math.max(1,Math.round(rate*.01f));
                byte[] buf=new byte[hop*frame]; double low=0,alpha=1-Math.exp(-2*Math.PI*150/rate);
                var envelope=new ArrayList<Float>(); var onset=new ArrayList<Float>();
                float prev=0;
                for(int w=0;w<18000;w++){
                    if(Thread.currentThread().isInterrupted())throw new InterruptedException();
                    int n=pcm.readNBytes(buf,0,buf.length);if(n<frame)break;
                    double sum=0;int samples=n/frame;
                    for(int i=0;i<samples*frame;i+=frame){
                        double mono=0;
                        for(int ch=0;ch<channels;ch++){int p=i+ch*2;mono+=(short)((buf[p]&255)|(buf[p+1]<<8))/32768.0;}
                        low+=alpha*(mono/channels-low);sum+=low*low;
                    }
                    float bass=clamp(Math.sqrt(sum/samples)*4,0,1);
                    envelope.add(bass);onset.add(Math.max(0,bass-prev));prev=bass;
                }
                if(envelope.size()<300)throw new IOException("Трек слишком короткий");
                var sorted=new ArrayList<>(envelope);Collections.sort(sorted);
                float p90=sorted.get((int)((sorted.size()-1)*.90)),median=sorted.get(sorted.size()/2);
                if(p90<.015f)throw new IOException("Бас почти отсутствует");
                // Normalized autocorrelation of positive bass onsets (60–200 BPM).
                double mean=onset.stream().mapToDouble(Float::doubleValue).average().orElse(0);
                double best=0;int lagBest=0;
                for(int lag=30;lag<=100;lag++){
                    double cross=0,aa=0,bb=0;
                    for(int i=lag;i<onset.size();i++){double x=onset.get(i)-mean,y=onset.get(i-lag)-mean;cross+=x*y;aa+=x*x;bb+=y*y;}
                    double corr=cross/Math.sqrt(Math.max(1e-12,aa*bb));
                    if(corr>best){best=corr;lagBest=lag;}
                }
                float bpm=best>=.12&&lagBest>0?60*rate/(hop*lagBest):0;
                return new Stats(bpm,p90,median,(float)best,Math.round(envelope.size()*hop/rate));
            }
        }
    }
    public static Result recommend(Path file,Path dealer,YarisSettings current)throws Exception{
        Stats t=analyze(file),r=null;
        if(dealer!=null){try{r=dealer.equals(file)?t:analyze(dealer);}catch(InterruptedException e){throw e;}catch(Exception ignored){}}
        TrackPreset base=TrackPreset.BUILTIN.get(TrackPreset.DEALER);
        double gain=r!=null?base.gain()*r.bass90()/t.bass90():.75*.45/t.bass90();
        float speed=t.bpm()>0?clamp(.5*t.bpm()/(r!=null&&r.bpm()>0?r.bpm():135),.25,1.5):.5f;
        boolean isDealer=TrackPreset.DEALER.equals(TrackPreset.detect(file.getFileName().toString()));
        TrackPreset p=new TrackPreset("yaris",base.intensity(),isDealer?base.speed():speed,isDealer?base.gain():clamp(gain,.25,2),0,base.width(),base.height(),0,current.saturation,true,true,new HashSet<>(current.targets));
        return new Result(t,p,r!=null);
    }
}

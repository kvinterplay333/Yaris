package io.github.kvinterplay333.yaris;
import javax.sound.sampled.*;
import java.nio.file.*;
import java.io.*;
public final class AudioEngine implements AutoCloseable {
    private volatile float bass;
    private record Beat(long time,float strength){}
    private volatile Beat beat=new Beat(0,0);
    private float beatAverage,previousBass;
    private synchronized void updateBeat(float value){
        if(!active()||paused)return;
        long now=System.nanoTime();
        beatAverage+=.045f*(value-beatAverage);
        if(now-beat.time()>145_000_000L && value>.10f && value>beatAverage*1.14f+.025f && value-previousBass>.018f){beat=new Beat(now,Math.min(1,.35f+value*.85f));}
        previousBass=value;
    }
    public float bounce(float speed){
        if(paused||!playing)return 0;
        var b=beat;
        double age=(System.nanoTime()-b.time())/1e9*Math.max(.25f,speed);
        if(b.time()==0||age<0||age>.48)return 0;
        return (float)(b.strength()*Math.exp(-age*7)*Math.cos(age*2*Math.PI/.29));
    }
    private volatile boolean paused;
    public synchronized void pause(boolean value){paused=value; if(value){bass=0;beat=new Beat(0,0);beatAverage=previousBass=0;} var line=output; if(line!=null&&line.isOpen()){if(value)line.stop();else line.start();}notifyAll();}
    private synchronized boolean awaitResume() throws InterruptedException {while(active()&&paused)wait();return active();}
    private volatile boolean playing;
    private volatile Thread worker;
    private volatile String error="";
    public String error(){return error;}
    private boolean active(){return playing&&Thread.currentThread()==worker;}
    private volatile SourceDataLine output;
    public float bass() { return paused?0:bass; }
    public boolean playing() { return playing; }
    private static boolean mp3(Path p){return p.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".mp3");}
    private static AudioInputStream open(Path p) throws Exception {
        return mp3(p)?new javazoom.spi.mpeg.sampled.file.MpegAudioFileReader().getAudioInputStream(p.toFile()):AudioSystem.getAudioInputStream(p.toFile());
    }
    private static AudioInputStream decode(Path p,AudioFormat f,AudioInputStream input){
        return mp3(p)?new javazoom.spi.mpeg.sampled.convert.MpegFormatConversionProvider().getAudioInputStream(f,input):AudioSystem.getAudioInputStream(f,input);
    }
    private static SourceDataLine openOutput(AudioFormat f) throws LineUnavailableException {
        var info=new DataLine.Info(SourceDataLine.class,f);
        try {
            var line=AudioSystem.getSourceDataLine(f);
            try{line.open(f,Math.max(f.getFrameSize()*256,(int)(f.getFrameRate()*f.getFrameSize()/10)));return line;}
            catch(Exception e){line.close();}
        }catch(Exception e){System.err.println("[Yaris] Default audio output: "+e);}
        for(var m:AudioSystem.getMixerInfo()){
            try{
                var mixer=AudioSystem.getMixer(m);
                if(!mixer.isLineSupported(info))continue;
                var line=(SourceDataLine)mixer.getLine(info);
                try{line.open(f);System.out.println("[Yaris] Audio output: "+m.getName());return line;}
                catch(Exception e){line.close();}
            }catch(Exception e){System.err.println("[Yaris] Audio mixer "+m.getName()+": "+e);}
        }
        throw new LineUnavailableException("No available PCM playback device");
    }
    public synchronized void play(Path file, boolean loop, float volume) {
        close();
        playing = true;
        error="";
        worker = new Thread(() -> {
            try {
                do {
                    try (AudioInputStream input = open(file)) {
                        AudioFormat f = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, input.getFormat().getSampleRate(), 16, input.getFormat().getChannels(), 2*input.getFormat().getChannels(), input.getFormat().getSampleRate(), false);
                        try (AudioInputStream pcm = decode(file,f,input); SourceDataLine line = openOutput(f)) {
                            if(!active())return;
                            synchronized(this){if(!active())return;output=line;if(!paused)line.start();}
                            byte[] buf = new byte[512*f.getFrameSize()];
                            double low = 0;
                            double alpha = 1-Math.exp(-2*Math.PI*150/f.getSampleRate());
                            int n;
                            while (awaitResume() && (n=pcm.read(buf))>0) {
                                double sum=0;
                                for(int i=0;i+1<n;i+=2) {
                                    short s=(short)((buf[i]&255)|(buf[i+1]<<8));
                                    low += alpha*(s/32768.0-low);
                                    sum += low*low;
                                    short scaled=(short)(s*Math.max(0,Math.min(1,volume)));
                                    buf[i]=(byte)scaled; buf[i+1]=(byte)(scaled>>8);
                                }
                                bass=(float)Math.min(1,Math.sqrt(sum/Math.max(1,n/2))*4);
                                updateBeat(bass);
                                line.write(buf,0,n);
                            }
                            if(awaitResume()) line.drain();
                        }
                    }
                } while(active() && loop);
            } catch(Exception e) { if(active()){error=e.toString();System.err.println("Yaris audio: "+e);} }
            finally { if(Thread.currentThread()==worker){playing=false; bass=0; output=null;} }
        },"Yaris audio");
        worker.setDaemon(true); worker.start();
    }
    @Override public synchronized void close() {
        playing=false;
        if(output!=null) output.close();
        if(worker!=null) {
            worker.interrupt();
            worker=null;
        }
        bass=0;
        beat=new Beat(0,0);beatAverage=previousBass=0;
        notifyAll();
    }
}

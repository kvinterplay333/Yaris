package io.github.kvinterplay333.yaris;
import javax.sound.sampled.*;
import java.nio.file.*;
import java.io.*;
public final class AudioEngine implements AutoCloseable {
    private volatile float bass;
    private volatile boolean paused;
    public synchronized void pause(boolean value){paused=value; if(value)bass=0; var line=output; if(line!=null&&line.isOpen()){if(value)line.stop();else line.start();}notifyAll();}
    private synchronized boolean awaitResume() throws InterruptedException {while(active()&&paused)wait();return active();}
    private volatile boolean playing;
    private volatile Thread worker;
    private volatile String error="";
    public String error(){return error;}
    private boolean active(){return playing&&Thread.currentThread()==worker;}
    private volatile SourceDataLine output;
    public float bass() { return paused?0:bass; }
    public boolean playing() { return playing; }
    public synchronized void play(Path file, boolean loop, float volume) {
        close();
        playing = true;
        error="";
        worker = new Thread(() -> {
            try {
                do {
                    try (AudioInputStream input = AudioSystem.getAudioInputStream(file.toFile())) {
                        AudioFormat f = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, input.getFormat().getSampleRate(), 16, 1, 2, input.getFormat().getSampleRate(), false);
                        try (AudioInputStream pcm = AudioSystem.getAudioInputStream(f,input); SourceDataLine line = AudioSystem.getSourceDataLine(f)) {
                            line.open(f);
                            if(!active())return;
                            synchronized(this){if(!active())return;output=line;if(!paused)line.start();}
                            byte[] buf = new byte[2048];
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
        notifyAll();
    }
}

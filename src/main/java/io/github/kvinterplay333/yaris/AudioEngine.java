package io.github.kvinterplay333.yaris;
import javax.sound.sampled.*;
import java.nio.file.*;
import java.io.*;
public final class AudioEngine implements AutoCloseable {
    private volatile float bass;
    private volatile boolean playing;
    private Thread worker;
    private volatile SourceDataLine output;
    public float bass() { return bass; }
    public boolean playing() { return playing; }
    public synchronized void play(Path file, boolean loop, float volume) {
        close();
        playing = true;
        worker = new Thread(() -> {
            try {
                do {
                    try (AudioInputStream input = AudioSystem.getAudioInputStream(file.toFile())) {
                        AudioFormat f = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, input.getFormat().getSampleRate(), 16, 1, 2, input.getFormat().getSampleRate(), false);
                        try (AudioInputStream pcm = AudioSystem.getAudioInputStream(f,input); SourceDataLine line = AudioSystem.getSourceDataLine(f)) {
                            output = line;
                            line.open(f); line.start();
                            byte[] buf = new byte[2048];
                            double low = 0;
                            double alpha = 1-Math.exp(-2*Math.PI*150/f.getSampleRate());
                            int n;
                            while (playing && (n=pcm.read(buf))>0) {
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
                            if(playing) line.drain();
                        }
                    }
                } while(playing && loop);
            } catch(Exception e) { if(playing) System.err.println("Yaris audio: "+e); }
            finally { playing=false; bass=0; output=null; }
        },"Yaris audio");
        worker.setDaemon(true); worker.start();
    }
    @Override public synchronized void close() {
        playing=false;
        if(output!=null) output.close();
        if(worker!=null) {
            worker.interrupt();
            try { worker.join(); } catch(InterruptedException e) { Thread.currentThread().interrupt(); }
            worker=null;
        }
        bass=0;
    }
}

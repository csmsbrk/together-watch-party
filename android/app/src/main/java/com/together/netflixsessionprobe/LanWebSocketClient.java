package com.together.netflixsessionprobe;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Minimal ws:// client for the LAN-only Milestone 4 transport spike. */
public final class LanWebSocketClient {
    public interface Listener { void onState(String state); void onText(String text); }
    private final Listener listener;
    private volatile Socket socket;
    private volatile boolean running;

    public LanWebSocketClient(Listener listener){this.listener=listener;}

    public void connect(String host,int port){
        close(); running=true;
        new Thread(()->run(host,port),"Together-LAN-WebSocket").start();
    }

    private void run(String host,int port){
        try{
            listener.onState("CONNECTING");
            Socket s=new Socket(); socket=s; s.connect(new InetSocketAddress(host,port),4000); s.setSoTimeout(5000);
            BufferedInputStream in=new BufferedInputStream(s.getInputStream());
            BufferedOutputStream out=new BufferedOutputStream(s.getOutputStream());
            byte[] nonce=new byte[16]; new SecureRandom().nextBytes(nonce);
            String key=Base64.getEncoder().encodeToString(nonce);
            String request="GET /party HTTP/1.1\r\nHost: "+host+":"+port+"\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: "+key+"\r\nSec-WebSocket-Version: 13\r\n\r\n";
            out.write(request.getBytes(StandardCharsets.US_ASCII)); out.flush();
            String headers=readHeaders(in);
            if(!headers.startsWith("HTTP/1.1 101"))throw new IOException("Upgrade rejected");
            String expected=Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-1").digest((key+"258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.US_ASCII)));
            if(!headers.toLowerCase().contains("sec-websocket-accept: "+expected.toLowerCase()))throw new IOException("Bad accept key");
            s.setSoTimeout(0); listener.onState("CONNECTED");
            while(running){String text=readTextFrame(in);if(text!=null)listener.onText(text);}
        }catch(Exception e){if(running)listener.onState("ERROR: "+e.getClass().getSimpleName()+" "+e.getMessage());}
        finally{closeSocket();running=false;}
    }

    private String readHeaders(BufferedInputStream in)throws IOException{
        ByteArrayOutputStream b=new ByteArrayOutputStream();int state=0;
        while(b.size()<16384){int c=in.read();if(c<0)throw new EOFException();b.write(c);state=(state==0&&c=='\r')?1:(state==1&&c=='\n')?2:(state==2&&c=='\r')?3:(state==3&&c=='\n')?4:0;if(state==4)break;}
        return b.toString(StandardCharsets.US_ASCII.name());
    }

    private String readTextFrame(BufferedInputStream in)throws IOException{
        int b1=in.read(),b2=in.read();if(b1<0||b2<0)throw new EOFException();int opcode=b1&15;long len=b2&127;
        if(len==126)len=(readByte(in)<<8)|readByte(in);else if(len==127)throw new IOException("Large frame unsupported");
        if((b2&128)!=0)throw new IOException("Server frame unexpectedly masked");
        byte[] data=new byte[(int)len];int off=0;while(off<data.length){int n=in.read(data,off,data.length-off);if(n<0)throw new EOFException();off+=n;}
        if(opcode==8)throw new EOFException();if(opcode!=1)return null;return new String(data,StandardCharsets.UTF_8);
    }
    private int readByte(BufferedInputStream in)throws IOException{int b=in.read();if(b<0)throw new EOFException();return b;}
    public void close(){running=false;closeSocket();}
    private void closeSocket(){Socket s=socket;socket=null;if(s!=null)try{s.close();}catch(IOException ignored){}}
}


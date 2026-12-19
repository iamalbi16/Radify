import androidx.media3.datasource.*;
import androidx.media3.extractor.*;
import androidx.media3.extractor.flac.FlacExtractor;
import android.net.Uri;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import com.dd3boh.outertune.sources.*;
import okhttp3.OkHttpClient;

public class SourcePlaybackCheck {
 public static void main(String[] args)throws Exception {
    SourcesCheck.flac=Files.readAllBytes(Path.of(args[0]));
    var wire=new AddonWire(new OkHttpClient.Builder().addInterceptor(SourcesCheck::serve).build());
    var provider=new Provider(SourcesCheck.base,"Home",true,"");
    AtomicInteger original=new AtomicInteger(0),addon=new AtomicInteger(0);
    var fallback=new DataSource(){
     public long open(DataSpec request){original.incrementAndGet();return 4;}
     public int read(byte[] arr,int off,int len){return -1;}
     public void close(){}
     public Uri getUri(){return Uri.parse("ordinary://track");}
     public void addTransferListener(TransferListener l){}
    };
    var playback=new SourcePlayback(fallback, id->{
        addon.incrementAndGet();
        return id.equals("song")?wire.find(provider,SourcesCheck.track):null;
    });
    var spec=new DataSpec.Builder().setUri("https://example.invalid").setKey("song").build();
    assert playback.open(spec)==SourcesCheck.flac.length;
    assert !playback.getUri().toString().contains("private") && playback.getUri().toString().endsWith(".flac");
    var out=new ByteArrayOutputStream();
    var tmp=new byte[5301];
    int len;
    while((len=playback.read(tmp,0,tmp.length))>0)out.write(tmp,0,len);
    assert len==-1;
    assert Arrays.equals(out.toByteArray(),SourcesCheck.flac);
    playback.close();
    assert original.get()==0 && addon.get()==1;
    var missing=spec.buildUpon().setKey("missing").build();
    assert playback.open(missing)==4;
    playback.close();
    assert playback.open(missing.subrange(2))==4;
    assert playback.getUri().getScheme().equals("ordinary");
    playback.close();
    assert addon.get()==2 && original.get()==2;
    assert playback.open(spec)==SourcesCheck.flac.length;
    var input=new DefaultExtractorInput(playback,0,SourcesCheck.flac.length);
    var extractor=new FlacExtractor();
    assert extractor.sniff(input);
    input.resetPeekPosition();
    System.out.println("PASS media3 native FLAC sniff");
    extractor.init(new DummyExtractorOutput());
    int r=0,n=0;
    var pos=new PositionHolder();
    while(r==0 && ++n<1000)r=extractor.read(input,pos);
    assert r==-1 && input.getPosition()==SourcesCheck.flac.length;
    extractor.release();
    playback.close();
    System.out.println("PASS media3 extraction, reads "+n);
    System.out.println("PASS compiled SourcePlayback full FLAC read, redacted URI, ordinary fallback, per-track choice and seek isolation");
 }
}

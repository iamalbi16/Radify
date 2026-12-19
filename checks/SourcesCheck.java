import com.dd3boh.outertune.sources.*;
import okhttp3.*;
import org.json.*;
import java.nio.file.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;

// JDK 21. Run with -ea. OkHttp's interceptor answers every call in memory.
public final class SourcesCheck {
 static byte[] flac;
 static int count;
 static String base="https://music.example/private";
 static boolean bogus=false;
 static final RequestSong track=new RequestSong("Black & White","Test Artist",3,"Demo");
 static Response serve(Interceptor.Chain chain) throws IOException {
  var rq=chain.request();
  var url=rq.url();
  assert rq.header("Cookie")==null && rq.header("Authorization")==null;
  assert url.isHttps();
  count++;
  var out=new Response.Builder().request(rq).protocol(Protocol.HTTP_1_1).message("OK").code(200);
  String text;
  switch(url.encodedPath()){
   case "/private/manifest.json":
    text="""
     {"id":"demo", "name":"Home", "resources":["search","stream"],
     "settings":[{"key":"quality","options":[{"value":"mp3"},{"value":"hq","label":"FLAC"}]},
     {"key":"region","default":"IN"}]}
    """;
    break;
   case "/private/search":
    assert Objects.equals(url.queryParameter("title"),track.getTitle());
    assert Objects.equals(url.queryParameter("artist"),track.getArtist());
    assert Objects.equals(url.queryParameter("q"),"Black & White Test Artist");
    assert Objects.equals(url.queryParameter("quality"),"hq");
    assert Objects.equals(url.queryParameter("region"),"IN");
    text="""
    {"tracks":[{"title":"Black & White (Live)","artist":"Test Artist","duration":3,"id":"wrong"},
    {"title":"Black & White","artist":"Other Artist","duration":3,"id":"wrong"},
    {"title":"Black & White","artist":"Test Artist","duration":500,"id":"wrong"},
    {"title":"Black & White","artist":"Test Artist","duration":3,"id":"x/y","album":"Demo"}]}
    """;
    break;
   case "/private/stream/x%2Fy":
    assert "hq".equals(url.queryParameter("quality"));
    text="{\"url\":\"https://cdn.example/demo.flac\",\"quality\":\"LOSSLESS\"}";
    break;
   case "/demo.flac":
    var bytes=flac;
    if(bogus) bytes="ID3This is a compressed response".getBytes(StandardCharsets.US_ASCII);
    if(rq.header("Range")!=null){
     assert "bytes=128-".equals(rq.header("Range"));
     out.code(206).header("Content-Range","bytes 128-"+(flac.length-1)+"/"+flac.length);
     bytes=Arrays.copyOfRange(flac,128,flac.length);
    }
    return out.body(ResponseBody.create(bytes,MediaType.get("audio/flac"))).build();
   case "/locked/manifest.json":text="{\"id\":\"x\",\"bitchordAuth\":1}";break;
   case "/no/manifest.json":text="{\"id\":\"x\",\"resources\":[\"lyrics\"]}";break;
   case "/missing/manifest.json":out.code(404);text="{}";break;
   default: throw new AssertionError(url);
  }
  return out.body(ResponseBody.create(text,MediaType.get("application/json"))).build();
 }
 interface Action {void call() throws Exception;}
 static void rejected(Action run){
  try{ run.call();throw new AssertionError("unexpected success"); }
  catch(Exception ok){}
 }
 public static void main(String[] args) throws Exception{
  if(!SourcesCheck.class.desiredAssertionStatus())throw new AssertionError("enable assertions");
  flac=Files.readAllBytes(Path.of(args[0]));
  var codec=AddonWire.Companion;
  assert codec.address(base+"/manifest.json").equals(base);
  var code=Base64.getUrlEncoder().withoutPadding().encodeToString(("{\"url\":\""+base+"\"}").getBytes());
  assert codec.address("bitchord://add?code="+code).equals(base);
  for(String bad: List.of("file:///abc","http://music.example","https://user:pass@music.example","https://music.example/?token=abc"))
   rejected(()->codec.address(bad));
  var client=new AddonWire(new OkHttpClient.Builder().addInterceptor(SourcesCheck::serve).build());
  for (String bad: List.of("locked","no","missing")) rejected(()->client.manifest("https://music.example/"+bad,true));
  System.out.println("PASS base links, manifest, encoded links, private/auth-only, unsupported and missing addon checks");
  var provider=new Provider(base,"Demo",true,"");
  var muted=new Provider("https://muted.example","Muted",false,"");
  var later=new Provider("https://second.example","Second",true,"");
  var plan = new Plan(List.of(muted,provider,later),true,false,true);
  var saved=Plan.Companion.decode(plan.encode());
  assert saved.equals(plan) && saved.active(false).equals(List.of(provider,later)) && saved.active(true).isEmpty();
  assert new Plan(plan.getProviders(),true,true,false).active(false).isEmpty();
  assert new Plan(plan.getProviders(),false,true,true).active(true).size()==2;
  System.out.println("PASS order, disabled providers, serialization, metered and direct switches");
  var stream=client.find(provider,track);
  assert stream!=null && stream.getInfo().getSampleRate()==44100 && stream.getInfo().getBits()==24;
  assert stream.getTotal()==flac.length;
  assert Arrays.equals(stream.getResponse().body().bytes(),flac);
  var seek=client.open(stream.getUrl(),128,stream.getInfo(),0);
  assert seek.getTotal()==flac.length;
  assert Arrays.equals(seek.getResponse().body().bytes(),Arrays.copyOfRange(flac,128,flac.length));
  System.out.println("PASS matching, selected quality, URL encoding, 24-bit FLAC validation, exact bytes and range resume");
  bogus=true;
  rejected(()->client.find(provider,track));
  assert codec.match(track,new JSONArray("[{\"title\":\"Black & White (Live)\",\"artist\":\"Test Artist\"}]"))==null;
  System.out.println("PASS mislabeled ID3 and wrong version rejected. "+count+" simulated HTTP requests.");
 }
}

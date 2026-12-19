
// Offline JVM test for Radify Compact 0.14.0. Run in a separate JVM with -ea and org.json:json:20250517.
import com.dd3boh.outertune.ui.screens.settings.UpdateSettingsKt;
import java.net.*;
import java.io.*;
import java.lang.invoke.*;
import java.nio.charset.StandardCharsets;
import kotlin.Pair;

public class UpdateCheck {
 private static String payload;
 private static int status = 200;
 private static MethodHandle check;
 private static class MockRelease extends HttpURLConnection {
  MockRelease(URL url){super(url);}
  public void connect(){}
  public void disconnect(){}
  public boolean usingProxy(){return false;}
  public int getResponseCode(){
   assert !getInstanceFollowRedirects();
   assert getURL().toString().equals("https://api.github.com/repos/test-owner/test/releases/latest");
   assert getConnectTimeout() > 0 && getReadTimeout() > 0;
   return status;
  }
  public InputStream getInputStream(){return new ByteArrayInputStream(payload.getBytes(StandardCharsets.UTF_8));}
 }
 static void test(String tag, String file, String expect, boolean shouldLink) throws Throwable {
  payload = "{\"tag_name\":\""+tag+"\",\"assets\":[{\"name\":\""+file+"\"}]}";
  Pair<?,?> pair=(Pair<?,?>)check.invoke("test-owner/test");
  assert pair.getFirst().toString().contains(expect):pair;
  assert pair.getSecond().equals(shouldLink ? "https://github.com/test-owner/test/releases/latest" : ""):pair;
  System.out.println("PASS "+expect+" ("+tag+")");
 }
 @SuppressWarnings("deprecation")
 public static void main(String[] args) throws Throwable {
  if (!UpdateCheck.class.desiredAssertionStatus()) throw new AssertionError("Use -ea");
  URL.setURLStreamHandlerFactory(protocol -> new URLStreamHandler(){
   protected URLConnection openConnection(URL url){return new MockRelease(url);}
  });
  Class<?> owner = UpdateSettingsKt.class;
  check=MethodHandles.privateLookupIn(owner, MethodHandles.lookup()).findStatic(owner,
    "checkRepository",MethodType.methodType(Pair.class,String.class));
  test("v0.14.2","Radify-0.14.2-Compact.apk","New release",true);
  test("Radify-0.14.1-Compact","Radify-0.14.1-Compact.apk","New release",true);
  test("0.14.0","Radify-0.14.0-Compact.apk","No newer version",false);
  test("v0.12.99","Radify-0.12.99-Compact.apk","No newer version",false);
  test("v0.15.0","Radify-0.15.0-Compact.zip","No Radify Compact APK",false);
  test("v0.15.0-beta","Radify-0.15.0-Compact.apk","Unsupported release tag",false);
  status = 404;
  test("none","","HTTP 404",false);
 }
}

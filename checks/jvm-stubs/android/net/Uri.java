package android.net;
public class Uri {
  public static final Uri EMPTY=new Uri("");
  private final String address;
  private Uri(String s){address=s;}
  public static Uri parse(String s){return new Uri(s);}
  public String toString(){return address;}
  public String getScheme(){return address.split(":")[0];}
  public String getLastPathSegment(){return address.substring(address.lastIndexOf('/')+1);}
}

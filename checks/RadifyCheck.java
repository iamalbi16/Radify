import static com.dd3boh.outertune.ui.screens.settings.UpdateSettingsKt.*;
import com.dd3boh.outertune.ui.theme.RadifyPalette;
import com.dd3boh.outertune.utils.CompactDefaults;
import static com.dd3boh.outertune.constants.PreferenceKeysKt.*;
import androidx.datastore.preferences.core.*;
public class RadifyCheck {
 private static long argb(Object scheme, String field) throws Exception {
  for (var getter: scheme.getClass().getMethods()){
   if(getter.getName().startsWith("get"+field+"-") && getter.getParameterCount()==0)
    return ((Number)getter.invoke(scheme)).longValue() >>> 32;
  }
  throw new AssertionError("Unknown Material colour "+field);
 }
 private static void testColors() throws Exception {
  for (var palette: RadifyPalette.values()){
   if(palette==RadifyPalette.System) continue;
   var scheme=palette.colors(true);
   assert argb(scheme,"Background")==0xFF000000L;
   assert argb(scheme,"Surface")==0xFF000000L;
   assert argb(scheme,"Primary")==palette.getAccent();
   assert argb(scheme,"PrimaryContainer")==palette.getDock();
   assert argb(scheme,"OnSurface")==palette.getInk();
   assert argb(palette.colors(false),"Background")==0xFF19191DL;
   System.out.println("PASS "+palette.name()+" Material colours, pure black and charcoal");
  }
 }
 public static void main(String[] args) throws Exception {
  testColors();
  var migration=CompactDefaults.INSTANCE;
  var settings=PreferencesFactory.createMutable();
  for(int i=0;i<2;i++){
   if(i==1){
    settings.set(getOobeStatusKey(),8);
    settings.set(getAccountNameKey(),"Sample");
    settings.set(getInnerTubeCookieKey(),"test-marker");
    settings.set(getPauseListenHistoryKey(),true);
    settings.set(getUpdateCheckEnabledKey(),true);
    settings.set(getAutoInstallUpdatesKey(),true);
    settings.set(getBackgroundCheckHoursKey(),24);
    settings.set(getUsageCountEnabledKey(),true);
   }
   assert (boolean)migration.shouldMigrate(settings,null);
   var data=(Preferences)migration.migrate(settings,null);
   assert data.get(getRadifyThemeKey()).equals("Volt");
   assert data.get(getPureBlackKey());
   assert data.get(getDarkModeKey()).equals("ON");
   assert data.get(getPlayerBackgroundStyleKey()).equals("FOLLOW_THEME");
   assert !data.get(getAutoInstallUpdatesKey()) && !data.get(getUpdateCheckEnabledKey());
   assert data.get(getBackgroundCheckHoursKey())==0 && !data.get(getUsageCountEnabledKey());
   if(i==1){
    assert data.get(getOobeStatusKey())==8;
    assert data.get(getPauseListenHistoryKey());
    assert data.get(getAccountNameKey()).equals("Sample");
    assert data.get(getInnerTubeCookieKey()).equals("test-marker");
   }
   var revised=data.toMutablePreferences();
   revised.set(getRadifyThemeKey(),"Moss");
   revised.set(getPureBlackKey(),false);
   assert !(boolean)migration.shouldMigrate(revised,null);
  }
  assert RadifyPalette.Volt.getDock()==0xFF8116E0L;
  assert RadifyPalette.Volt.getAccent()==0xFFD0FF00L;
  assert RadifyPalette.Volt.getInk()==0xFFFEFFFCL;
  assert RadifyPalette.values().length==7;
  assert validRepository("test-owner/Radify.android");
  assert !validRepository("../wrong");
  assert !validRepository("owner/app/releases");
  assert !validRepository("user/test?ref=abc");
  assert releaseNumber("v0.13.8").equals(java.util.List.of(0,13,8));
  assert releaseNumber("Radify-0.13.8-Compact").equals(java.util.List.of(0,13,8));
  assert releaseNumber("0.13.8-beta")==null;
  assert releaseNumber("0.13")==null;
  assert releaseNumber("1.two.3")==null;
  System.out.println("PASS repository and tag validation");
  System.out.println("PASS fresh / upgrade / retained preferences / no repeated reset / Volt colours");
 }
}

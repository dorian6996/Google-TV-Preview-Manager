package local.gtvpm.manager;
import android.content.*;
import android.content.pm.*;
import android.security.keystore.*;
import com.android.apksig.ApkSigner;
import java.io.*;
import java.nio.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.zip.*;

final class Generator {
 static final String alias="gtvpm.modules.v1";
 static KeyStore store()throws Exception{KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);return s;}
 static boolean ready(){try{return store().containsAlias(alias);}catch(Exception e){return false;}}
 static synchronized void create(Context c)throws Exception{
  if(store().containsAlias(alias))return;
  SharedPreferences p=Feeds.prefs(c);
  if(p.contains("keyCreated"))throw new IllegalStateException("Ключ недоступен");
  KeyPairGenerator gen=KeyPairGenerator.getInstance("RSA","AndroidKeyStore");
  gen.initialize(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_SIGN|KeyProperties.PURPOSE_VERIFY)
   .setKeySize(2048).setDigests(KeyProperties.DIGEST_SHA256,KeyProperties.DIGEST_SHA512)
   .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1).build());
  gen.generateKeyPair();
  p.edit().putBoolean("keyCreated",true).commit();
 }
 static boolean valid(String id){return id!=null&&id.length()<200&&id.matches("[a-zA-Z0-9_.]+[.]gtvpm[.]r[a-f0-9]{12}");}
 static boolean owned(Context ctx,String id){
  if(!valid(id))return false;
  // Known by structure, not by key: the key is lost with the manager while its modules stay.
  // A look-alike gains only public cards, and Android still confirms every removal.
  ProviderInfo p=ctx.getPackageManager().resolveContentProvider(id+".rows",0);
  return p!=null&&id.equals(p.packageName)&&"local.gtvpm.PUBLISH".equals(p.readPermission)&&"local.gtvpm.slot.Row".equals(p.name);
 }
 static String between(String left,String right){
  String tail=".gtvpm.r"+UUID.randomUUID().toString().replace("-","").substring(0,12);
  String prefix=left==null?"":left;
  for(int i=0;i<=prefix.length();i++){
   for(char a='a';a<='z';a++){
    String test=prefix.substring(0,i)+a+tail;
    if(test.compareTo(prefix)>0&&(right==null||test.compareTo(right)<0))return test;
   }
  }
  String fallback=prefix+tail;
  if(left!=null&&(right==null||fallback.compareTo(right)<0))return fallback;
  return null;
 }
 static byte[] asset(Context c,String name)throws IOException{
  try(InputStream in=c.getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0)out.write(buf,0,n);return out.toByteArray();
  }
 }
 // Only our compiled template is accepted. Preserve string indices used by binary XML nodes.
 static byte[] manifest(byte[] raw,String id,String title)throws IOException{
  ByteBuffer b=ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
  int pool=b.getInt(12),count=b.getInt(16),start=b.getInt(28);
  if(b.getInt(8)!=0x1c0001||b.getInt(20)!=0||b.getInt(24)!=0||start!=28+count*4)throw new IOException("Unexpected resource layout");
  ByteBuffer out=ByteBuffer.allocate(raw.length+8192).order(ByteOrder.LITTLE_ENDIAN);
  out.put(raw,0,8+start);int edits=0;
  for(int i=0;i<count;i++){
   int pos=8+start+b.getInt(36+4*i);
   int len=b.getShort(pos)&65535;
   String s=new String(raw,pos+2,2*len,"UTF-16LE");
   if(s.equals("RowTemplateTitle")){s=title;edits++;}
   else if(s.startsWith("local.gtvpm.template")){s=id+s.substring("local.gtvpm.template".length());edits++;}
   out.putInt(36+4*i,out.position()-8-start);
   out.putShort((short)s.length()).put(s.getBytes("UTF-16LE")).putShort((short)0);
  }
  if(edits!=3)throw new IOException("Invalid template");
  while(out.position()%4!=0)out.put((byte)0);
  out.putInt(12,out.position()-8);
  out.put(raw,8+pool,raw.length-8-pool);out.putInt(4,out.position());
  return Arrays.copyOf(out.array(),out.position());
 }
 static File build(Context c,String id,String title)throws Exception{
  if(!valid(id)||title.length()>60||title.trim().isEmpty())throw new IllegalArgumentException();
  KeyStore ks=store();
  PrivateKey key=(PrivateKey)ks.getKey(alias,null);
  X509Certificate cert=(X509Certificate)ks.getCertificate(alias);
  if(key==null||cert==null)throw new IllegalStateException();
  File raw=new File(c.getCacheDir(),"module.tmp"),signed=new File(c.getCacheDir(),id+".apk");
  try(ZipOutputStream z=new ZipOutputStream(new FileOutputStream(raw))){
   z.putNextEntry(new ZipEntry("AndroidManifest.xml"));z.write(manifest(asset(c,"manifest.bin"),id,title));z.closeEntry();
   z.putNextEntry(new ZipEntry("classes.dex"));z.write(asset(c,"helper.bin"));z.closeEntry();
  }
  ApkSigner.SignerConfig signer=new ApkSigner.SignerConfig.Builder("module",key,Collections.singletonList(cert)).build();
  new ApkSigner.Builder(Collections.singletonList(signer)).setInputApk(raw).setOutputApk(signed).setMinSdkVersion(26)
   .setV1SigningEnabled(false).setV2SigningEnabled(true).setV3SigningEnabled(false).setV4SigningEnabled(false).build().sign();
  PackageInfo pi=c.getPackageManager().getPackageArchiveInfo(signed.getPath(),PackageManager.GET_SIGNATURES);
  if(pi==null||!id.equals(pi.packageName)||pi.signatures==null||!Arrays.equals(cert.getEncoded(),pi.signatures[0].toByteArray()))throw new IOException("APK verification failed");
  return signed;
 }
}

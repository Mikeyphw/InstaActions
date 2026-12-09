package com.mikeyphw.instaactions;

import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.security.MessageDigest;
import java.util.ArrayList;

/** Exact supplied IG459 base only. IG455 descriptors must never be used here. */
final class R1CRCA03Bindings {
    static final String VERSION="459.0.0.0.54";
    static final long VERSION_CODE=386505943L;
    static final long BYTES=258786583L;
    static final String SHA="373badf9a5c4c21968778a233ba590c5e2d240389c97c56de0ae563bc9c44846";
    static final int DATA_KEY=0xdf82522e;
    static final long CONFIG_KEY=0x81086b00452faeL;
    // Complete concrete CmZ(I):Boolean declaration inventory for this exact APK.
    static final String[] DATA_OWNERS={"com.instagram.model.mediasize.ExtendedImageUrl",
        "X.02kd","com.facebook.graphql.modelutil.TypeModelGraphQLData","X.02li","X.03ds","X.06a2",
        "X.06za","X.06zk","X.071z","X.07Uj","X.07Um",
        "com.facebook.graphservice.modelutil.GraphServicesData","X.005P","X.005R","X.08PE",
        "X.03IY","X.048J","X.0AXV","X.0JuH","X.0NsB","X.0NsD","X.0NsE","X.047L"};
    static final String[] CONFIG_OWNERS={"X.02ly","X.02ql","X.02tA","X.06xN","X.080m","X.0V55"};
    static boolean supports(String version,long code){return VERSION.equals(version)&&code==VERSION_CODE;}
    static String attest(File apk)throws Exception{
        if(apk==null||!apk.isFile()||apk.length()!=BYTES)return "APK_SIZE_MISMATCH";
        long modified=apk.lastModified();long total=0;MessageDigest sha=MessageDigest.getInstance("SHA-256");
        try(FileInputStream in=new FileInputStream(apk)){
            byte[] buffer=new byte[128*1024];int n;
            while((n=in.read(buffer))!=-1){total+=n;if(total>BYTES)return "APK_CHANGED";sha.update(buffer,0,n);}
        }
        if(total!=BYTES||apk.length()!=BYTES||apk.lastModified()!=modified)return "APK_CHANGED";
        StringBuilder hex=new StringBuilder(64);for(byte v:sha.digest())hex.append(String.format(java.util.Locale.ROOT,"%02x",v&255));
        return SHA.contentEquals(hex)?"ATTESTED":"APK_SHA_MISMATCH";
    }
    static Class<?> type(ClassLoader loader,String name)throws ReflectiveOperationException{return Class.forName(name,false,loader);}
    static Method exact(ClassLoader loader,String owner,String name,Class<?> ret,boolean isStatic,Class<?>... args)throws ReflectiveOperationException{
        Method m=type(loader,owner).getDeclaredMethod(name,args);
        if(m.getReturnType()!=ret||Modifier.isStatic(m.getModifiers())!=isStatic||Modifier.isAbstract(m.getModifiers()))throw new NoSuchMethodException("signature mismatch");
        return m;
    }
    static Field field(Class<?> owner,String name,Class<?> type)throws ReflectiveOperationException{
        Field f=owner.getDeclaredField(name);
        if(f.getType()!=type||!Modifier.isPublic(f.getModifiers())||Modifier.isStatic(f.getModifiers()))throw new NoSuchFieldException("field mismatch");return f;
    }
    private R1CRCA03Bindings(){}
}

package com.mikeyphw.instaactions;

import java.io.File;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import static com.mikeyphw.instaactions.R1CRCA03Capture.Site;
import static com.mikeyphw.instaactions.R1CRCA03Bindings.*;

/** IG459 observers. A failed optional binding cannot prevent core capture.
 * No old IG455 gate, model mutation, network operation, or native method invocation. */
final class R1CRCA03Runtime {
    enum Kind { REELS, FEED, COUNT, DATA, CONFIG, FALLBACK, MODEL, CACHE, MENU, PAGER }
    interface Binder {void bind(Method method,Kind kind,String id)throws Throwable;}
    interface Resolve {Method method()throws Throwable;}
    static final R1CRCA03Capture CAPTURE=new R1CRCA03Capture();
    private static final Map<String,String> bindings=new LinkedHashMap<>();
    private static volatile String status="NOT_REQUESTED";
    private static volatile boolean coreReady,attested;
    private static volatile boolean busy;
    private static boolean terminal;
    private static Field reelSelector,countSelector,reelInput,inputBacking,reelStateInput,reelState,menuConfig,menuSource,cache,cacheValue;
    private static Class<?> inputType,stateType;
    private static final ThreadLocal<Frame> CURRENT=new ThreadLocal<>();
    private static final class Frame {
        final R1CRCA03Capture.Ticket ticket;final Kind kind;
        final int[][] samples=new int[Site.values().length][4];int dataDepth,configDepth;
        WeakReference<Object> backing=new WeakReference<>(null);
        Frame(R1CRCA03Capture.Ticket t,Kind k){ticket=t;kind=k;}
        void add(Site s,int b){if(samples[s.ordinal()][b]<16)samples[s.ordinal()][b]++;}
    }
    static final class Call {
        final Kind kind;final R1CRCA03Capture.Ticket ticket;Frame frame,prior;
        boolean scope,outer;int bucket=3;
        Call(Kind k,R1CRCA03Capture.Ticket t){kind=k;ticket=t;}
    }
    static boolean ready(){return coreReady&&!busy;}
    static synchronized boolean shouldRequest(boolean retry){return !busy&&!terminal&&!coreReady&&(retry||"NOT_REQUESTED".equals(status));}
    static synchronized String status(){return status+" · core="+(coreReady?"READY":"NOT_READY")+" · exact APK="+attested;}
    static synchronized String coverage(){StringBuilder b=new StringBuilder(status());for(Map.Entry<String,String> e:bindings.entrySet())b.append('\n').append(e.getKey()).append('=').append(e.getValue());return b.toString();}
    static synchronized void request(String version,long code,String path,ClassLoader loader,Binder binder,boolean retry){
        if(busy||terminal||coreReady)return;
        if(!retry&&!"NOT_REQUESTED".equals(status))return;
        if(!supports(version,code)){status="REFUSED_VERSION_CODE";terminal=true;return;}
        if(path==null||loader==null||binder==null){status="MISSING_INPUT_RETRY_AVAILABLE";return;}
        busy=true;status="CHECKING_EXACT_APK";
        try{
            Thread worker=new Thread(()->prepare(path,loader,binder),"ina-rca03-prepare");
            worker.setDaemon(true);worker.setPriority(Thread.MIN_PRIORITY);worker.start();
        }catch(Throwable failed){busy=false;status="WORKER_START_FAILED_RETRY_AVAILABLE";}
    }
    static synchronized void note(String id,String value){bindings.put(id,value);}
    private static boolean install(String id,Kind kind,Resolve resolve,Binder binder){
        Method m;
        try{m=resolve.method();}catch(Throwable failed){note(id,"RESOLUTION_FAILED_"+failed.getClass().getSimpleName());return false;}
        // A failed registration may have side effects in ART. Never blindly replay.
        note(id,"REGISTERING");
        try{binder.bind(m,kind,"ina-rca03-"+id);note(id,"INSTALLED");return true;}
        catch(Throwable failed){note(id,"REGISTRATION_UNCERTAIN_RESTART_REQUIRED_"+failed.getClass().getSimpleName());return false;}
    }
    private static void prepare(String path,ClassLoader loader,Binder binder){
        try{
            String verification=attest(new File(path));
            if(!"ATTESTED".equals(verification)){synchronized(R1CRCA03Runtime.class){status=verification;terminal=true;}return;}
            attested=true;status="RESOLVING_CORE_REELS";
            // Only exact selector and return type are mandatory; field probes are optional.
            Method core=exact(loader,"X.0SR3","invoke",Object.class,false);
            reelSelector=field(core.getDeclaringClass(),"$t",int.class);
            try{
                reelInput=field(core.getDeclaringClass(),"A03",Object.class);
                inputType=type(loader,"X.06t5");inputBacking=field(inputType,"A01",type(loader,"X.0ApC"));
                reelStateInput=field(core.getDeclaringClass(),"A02",Object.class);
                stateType=type(loader,"X.0AK4");reelState=field(stateType,"A0w",type(loader,"X.00k0"));
                note("input-shapes","READY");
            }catch(Throwable optional){note("input-shapes","PARTIAL_OR_UNAVAILABLE");}
            boolean coreOk=install("reels-selector1",Kind.REELS,()->core,binder);
            if(!coreOk){synchronized(R1CRCA03Runtime.class){status="CORE_REGISTRATION_UNCERTAIN_RESTART_REQUIRED";terminal=true;}return;}
            coreReady=true;status="CORE_READY_PREPARING_OPTIONAL_OBSERVERS";
            install("feed-ufi",Kind.FEED,()->exact(loader,"X.01EA","A02",type(loader,"X.05Kx"),false,
                type(loader,"X.0Nfo"),type(loader,"X.00k0"),type(loader,"X.0IBA"),type(loader,"X.05Jz"),type(loader,"X.01Eg")),binder);
            install("count-selector2",Kind.COUNT,()->{
                Method m=exact(loader,"X.0JNk","invoke",Object.class,false);
                countSelector=field(m.getDeclaringClass(),"$t",int.class);return m;
            },binder);
            for(String owner:DATA_OWNERS)install("data-"+owner,Kind.DATA,()->exact(loader,owner,"CmZ",Boolean.class,false,int.class),binder);
            for(String owner:CONFIG_OWNERS)install("config-"+owner,Kind.CONFIG,()->exact(loader,owner,"BDO",boolean.class,false,long.class),binder);
            install("session-fallback",Kind.FALLBACK,()->exact(loader,"X.0DvZ","A02",boolean.class,true,type(loader,"com.instagram.common.session.UserSession")),binder);
            install("model-read",Kind.MODEL,()->exact(loader,"X.06za","Bwj",Object.class,false,int.class),binder);
            install("livetree-cache-refresh",Kind.CACHE,()->{
                Class<?> model=type(loader,"X.06za"),backing=type(loader,"X.06zk");
                cache=field(model,"A09",backing);cacheValue=field(backing,"A3U",Boolean.class);
                return exact(loader,"X.06za","A08",void.class,true,model,int[].class);
            },binder);
            install("menu-origin",Kind.MENU,()->{
                Class<?> owner=type(loader,"X.0A5C"),config=type(loader,"com.instagram.clips.intf.ClipsViewerConfig");
                menuConfig=field(owner,"A0I",config);menuSource=field(config,"A00",type(loader,"com.instagram.clips.intf.ClipsViewerSource"));
                return exact(loader,"X.0A5C","A07",ArrayList.class,false,type(loader,"X.04eU"),type(loader,"X.0MGz"));
            },binder);
            install("pager",Kind.PAGER,()->exact(loader,"X.09Tw","Dz0",type(loader,"android.view.View"),false,int.class),binder);
            synchronized(R1CRCA03Runtime.class){status="PREPARATION_COMPLETE_CHECK_COVERAGE";terminal=true;}
        }catch(Throwable failed){synchronized(R1CRCA03Runtime.class){status="PREPARATION_FAILED_"+failed.getClass().getSimpleName()+(coreReady?"_CORE_RETAINED":"_RETRY_AVAILABLE");terminal=coreReady;}}
        finally{synchronized(R1CRCA03Runtime.class){busy=false;}}
    }
    private static int presence(Field f,Object instance,Class<?> expected){
        try{Object v=f.get(instance);return v==null?1:expected.isInstance(v)?0:2;}catch(Throwable failed){return 2;}
    }
    private static Object backing(Object receiver){
        try{Object input=reelInput.get(receiver);return inputType.isInstance(input)?inputBacking.get(input):null;}
        catch(Throwable failed){return null;}
    }
    private static int state(Object receiver){
        try{Object v=reelStateInput.get(receiver);return v==null?1:stateType.isInstance(v)?reelState.get(v)==null?1:0:2;}catch(Throwable failed){return 2;}
    }
    private static boolean key(Object arg){return arg instanceof Integer&&((Integer)arg).intValue()==DATA_KEY;}
    private static boolean cacheKey(Object arg){if(!(arg instanceof int[])||((int[])arg).length>4096)return false;for(int k:(int[])arg)if(k==DATA_KEY)return true;return false;}
    private static int menu(Object receiver){
        try{Object cfg=menuConfig.get(receiver);Object v=cfg==null?null:menuSource.get(cfg);if(!(v instanceof Enum))return 3;
            String name=((Enum<?>)v).name();if("CLIPS_TAB".equals(name)||"CLIPS_TAB_HOMECOMING".equals(name))return 0;
            return name.startsWith("FEED_")||name.startsWith("REEL_FEED_")?1:2;
        }catch(Throwable ignored){return 3;}
    }
    static Call before(Kind kind,Object receiver,Object arg0,Object arg1){
        // Multipurpose getters can be hot. Reject unrelated keys before any lock.
        if((kind==Kind.DATA||kind==Kind.MODEL)&&!key(arg0))return null;
        if(kind==Kind.CONFIG&&(!(arg0 instanceof Long)||((Long)arg0).longValue()!=CONFIG_KEY))return null;
        if(!CAPTURE.recording()&&CURRENT.get()==null)return null;
        R1CRCA03Capture.Ticket ticket=CAPTURE.ticket();
        if(kind==Kind.REELS||kind==Kind.FEED||kind==Kind.COUNT){
            Frame prior=CURRENT.get();if(ticket==null&&prior==null)return null;
            Call c=new Call(kind,ticket);c.scope=true;c.prior=prior;
            boolean selected=false;
            try{selected=kind==Kind.FEED||(kind==Kind.REELS?reelSelector.getInt(receiver)==1:countSelector.getInt(receiver)==2);}catch(Throwable ignored){}
            if(selected&&ticket!=null){c.frame=new Frame(ticket,kind);
                if(kind==Kind.REELS){c.frame.add(Site.REELS_INPUT,presence(reelInput,receiver,inputType));c.frame.add(Site.REELS_STATE,state(receiver));c.frame.backing=new WeakReference<>(backing(receiver));}}
            // Mask nested unrelated selectors instead of attributing their getters to outer call.
            if(c.frame==null)CURRENT.remove();else CURRENT.set(c.frame);return c;
        }
        if(ticket==null)return null;
        if(kind==Kind.DATA||kind==Kind.CONFIG||kind==Kind.FALLBACK){
            Frame f=CURRENT.get();if(f==null||!CAPTURE.isCurrent(f.ticket))return null;
            if(kind==Kind.DATA&&f.kind==Kind.REELS&&(receiver==null||f.backing.get()!=receiver))return null;
            if(kind==Kind.CONFIG&&(!(arg0 instanceof Long)||((Long)arg0).longValue()!=CONFIG_KEY))return null;
            if(kind==Kind.FALLBACK&&f.kind!=Kind.REELS)return null;
            Call c=new Call(kind,f.ticket);c.frame=f;
            c.outer=kind==Kind.DATA?f.dataDepth++==0:kind==Kind.CONFIG?f.configDepth++==0:true;return c;
        }
        if(kind==Kind.CACHE&&!cacheKey(arg1))return null;
        Call c=new Call(kind,ticket);if(kind==Kind.MENU)c.bucket=menu(receiver);return c;
    }
    static void after(Call c,Object result,boolean successful,Object receiver,Object arg0){
        if(c==null)return;
        if(c.scope){
            try{if(successful&&c.frame!=null&&CURRENT.get()==c.frame){
                int bucket=result==null?2:0;
                if(c.kind==Kind.REELS&&result!=null){String n=result.getClass().getName();bucket="X.0COP".equals(n)?0:"X.0DWP".equals(n)?1:3;}
                if(c.kind==Kind.REELS&&bucket==0){
                    Frame f=c.frame;
                    int reason=f.samples[Site.REELS_INPUT.ordinal()][1]>0||f.samples[Site.REELS_STATE.ordinal()][1]>0?0:
                        f.samples[Site.REELS_DATA.ordinal()][1]>0&&f.samples[Site.REELS_DATA.ordinal()][0]==0?1:2;
                    f.add(Site.REELS_SINGLETON_REASON,reason);
                }
                CAPTURE.frame(c.ticket,c.kind==Kind.REELS?Site.REELS_UI:c.kind==Kind.FEED?Site.FEED_UI:Site.COUNT_UI,bucket,c.frame.samples);
            }}finally{if(c.prior==null)CURRENT.remove();else CURRENT.set(c.prior);}return;
        }
        if(c.frame!=null){
            Frame f=c.frame;try{
                if(successful&&c.outer&&CAPTURE.isCurrent(c.ticket)){
                    if(c.kind==Kind.DATA)f.add(f.kind==Kind.REELS?Site.REELS_DATA:f.kind==Kind.FEED?Site.FEED_DATA:Site.COUNT_DATA,R1CRCA03Capture.bool(result));
                    else if(c.kind==Kind.CONFIG&&f.kind!=Kind.COUNT)f.add(f.kind==Kind.REELS?Site.REELS_CONFIG:Site.FEED_CONFIG,R1CRCA03Capture.bool(result));
                    else if(c.kind==Kind.FALLBACK)f.add(Site.REELS_FALLBACK,R1CRCA03Capture.bool(result));
                }
            }finally{if(c.kind==Kind.DATA)f.dataDepth--;else if(c.kind==Kind.CONFIG)f.configDepth--;}return;
        }
        if(!successful||!CAPTURE.isCurrent(c.ticket))return;
        if(c.kind==Kind.MODEL)CAPTURE.model(c.ticket,receiver,false,R1CRCA03Capture.bool(result));
        else if(c.kind==Kind.CACHE){int b=3;try{Object backing=cache.get(arg0);if(backing!=null)b=R1CRCA03Capture.bool(cacheValue.get(backing));}catch(Throwable ignored){}CAPTURE.model(c.ticket,arg0,true,b);}
        else if(c.kind==Kind.MENU)CAPTURE.record(c.ticket,Site.MENU_SOURCE,c.bucket);
        else if(c.kind==Kind.PAGER)CAPTURE.record(c.ticket,Site.PAGER,result==null?2:0);
    }
    private R1CRCA03Runtime(){}
}

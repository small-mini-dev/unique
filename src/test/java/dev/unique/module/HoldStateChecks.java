package dev.unique.module;

public final class HoldStateChecks {
    public static void main(String[] args) {
        var state=new HoldState();
        check(state.release(true),"Idle hold bind disabled manually enabled Zoom");
        check(!state.release(false),"Idle hold bind enabled a disabled module");
        check(state.hold(false),"Physical hold did not activate");
        check(state.hold(true),"Repeated hold lost activation");
        check(!state.release(true),"Releasing hold did not restore disabled baseline");
        check(state.hold(true)&&state.release(true),"Releasing hold discarded manual-on baseline");
        var bind=new BindInput();var activation=new HoldState();boolean enabled=true;
        for(int i=0;i<5;i++)enabled=apply(bind.update(67,true,false,false),activation,enabled);
        check(enabled,"Menu ticks disabled the Home Zoom tile");
        enabled=apply(bind.update(67,true,true,false),activation,enabled);
        enabled=apply(bind.update(67,true,true,true),activation,enabled);
        enabled=apply(bind.update(67,true,false,false),activation,enabled);
        check(enabled,"Opening menu during a hold lost manual state");
        enabled=false;
        enabled=apply(bind.update(67,true,true,false),activation,enabled);
        enabled=apply(bind.update(67,true,true,true),activation,enabled);
        check(enabled,"Fresh physical hold failed after menu barrier");
        enabled=apply(bind.update(67,true,true,false),activation,enabled);
        check(!enabled,"Physical release retained temporary activation");
        System.out.println("Hold activation: manual state, temporary hold and menu barrier checks passed");
    }
    private static boolean apply(BindInput.Action action,HoldState state,boolean enabled) {
        return switch(action){case HOLD->state.hold(enabled);case RELEASE->state.release(enabled);default->enabled;};
    }
    private static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
}

package dev.codex.middleclickpearl.remaster;

import dev.codex.middleclickpearl.effect.EffectStyle;

public enum RemasterStyle {
    BLACK_HOLE("黑洞吞噬", "流动吸积盘、暗色视界，抽象人形残影旋缩进入核心。", 44, 24, EffectStyle.LAVA),
    IRIS("天穹之眼","金瞳睁开，圣印聚焦",65,14,3.4f,EffectStyle.ICE),
    CITY("霓虹城池","楼群升起，夜幕扫过",64,18,3.65f,EffectStyle.ICE),
    CUT("绯红断层","三道刀痕错位撕裂空间",33,7,1.7f,EffectStyle.ICE),
    WAVE("脉冲音墙","双色频谱随冲击跳动",43,9,2.2f,EffectStyle.ICE),
    STAR("星座连线","星点依次串成北斗七星",54,16,1.9f,EffectStyle.ICE),
    JUDGMENT("神圣惩戒","圣光压下，双膝跪地，身体向前重重扑倒",63,20),
    RIFT("裂空放逐","被扯向裂缝，身体弓起，逐寸卷入",58,18),
    FREEZE("冰棺封存","踉跄抱臂，寒冰从双脚逐渐封顶",61,20),
    SKY("升龙坠地","下颚受击，腾空后仰翻身，背部落地",62,10),
    ASH("余烬焚身","单膝跪下，手臂求援，余烬由下而上飘散",65,16),
    PUPPET("断线木偶","手腕被提起，悬空垂头，丝线断裂后瘫落",70,32),
    VORTEX("风眼卷袭","旋风将四肢拉开，翻滚升空消散",55,14),
    PIN("重力钉杀","肩部被钉住，屈膝后仰倒向地面",51,12),
    SCAN("量子拆解","双臂失衡，光栅从头至脚分解皮肤",54,13),
    TIDE("溺海沉降","气泡上浮，伸手挣扎，被潮汐拖入水下",64,24),
    PETAL("落樱一闪","侧身捂肩，刀光横过，身体侧倒化作花瓣",57,17),
    REWIND("时间折返","重击倒地，短暂倒流，再次砸落定格",76,16);
    public boolean actor(){return size<0;}
    RemasterStyle(String title,String description,int ticks,int impact){
        this(title,description,ticks,impact,-1,EffectStyle.ICE);
    }

    public final String title, description;
    public final int ticks, impact;
    public final float size;
    public final EffectStyle audio;
    RemasterStyle(String title, String description, int ticks, int impact, EffectStyle audio) {
        this(title,description,ticks,impact,0,audio);
    }
    RemasterStyle(String title,String description,int ticks,int impact,float size,EffectStyle audio) {
        this.size=size;
        this.title = title; this.description = description; this.ticks = ticks; this.impact = impact; this.audio = audio;
    }
}

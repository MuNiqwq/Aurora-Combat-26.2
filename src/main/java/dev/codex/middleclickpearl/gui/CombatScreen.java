package dev.codex.middleclickpearl.gui;

import static dev.codex.middleclickpearl.gui.StudioTheme.*;
import dev.codex.middleclickpearl.AuroraClient;
import dev.codex.middleclickpearl.announcement.AnnouncementPainter;
import dev.codex.middleclickpearl.announcement.AnnouncementSounds;
import dev.codex.middleclickpearl.announcement.AnnouncementStyle;
import dev.codex.middleclickpearl.config.CombatConfig;
import dev.codex.middleclickpearl.config.InputRouter;
import dev.codex.middleclickpearl.effect.FinishChoice;
import dev.codex.middleclickpearl.BedEffects;
import dev.codex.middleclickpearl.LrBlade;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

public final class CombatScreen extends GlassScreen {
    private static final int[] ORDER = {0, 1, 13, 7, 4, 10, 11, 12, 5, 8, 3};
    private int sidebar, header, bannerHeight;
    private String bannerTitle, bannerDetail;
    private enum Kind { ACTION, NAVIGATION, CLOSE, TOGGLE, CARD, PRIMARY, QUIET, KEY, FILTER }
    private static final String[] TABS = {"总览", "击杀特效", "", "按键设置", "击杀播报", "击杀判定", "", "特效参数", "自由快捷栏", "", "挖床特效", "投掷拖尾", "刀皮", "击中特效"};
    private final Screen parent;
    private final List<Label> labels = new ArrayList<>();
    private int tab, scroll, contentHeight, bindingTarget;
    private int px, py, pw, ph, bx, by, bw, bottom;
    private String status = "自动保存";
    private int statusColor = MUTED;

    private record Label(int y, String text, int color, boolean wrap) { }

    public CombatScreen(Screen parent) {
        super(Component.literal("极光战斗工坊"));
        this.parent = parent;
    }

    private CombatConfig config() { return AuroraClient.config; }

    @Override
    protected void init() {
        pw = Math.min(width - 16, 652);
        ph = Math.min(height - 16, 388);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        sidebar = pw < 420 ? 82 : pw < 540 ? 100 : 126;
        header = ph < 300 ? 33 : 46;
        int pad = pw < 420 ? 10 : 18;
        bx = px + sidebar + pad;
        by = py + header + 4;
        bw = pw - sidebar - pad * 2;
        bottom = py + ph - 12;
        rebuild();
    }

    void openTab(int index) {
        stopLive();
        entryX=-1;hoverPreview=false;
        tab = index;
        scroll = bindingTarget = 0;
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        labels.clear();
        int gap = ph < 300 ? 4 : 10;
        int step = Math.min(32, (ph - header - 2 * gap - (ph >= 310 ? 28 : 5)) / ORDER.length);
        for (int i = 0; i < ORDER.length; i++) {
            int index = ORDER[i];
            int y = by + i * step + (i >= 1 ? gap : 0) + (i >= 5 ? gap : 0);
            PanelButton nav = new PanelButton(px + 6, y, sidebar - 12, step - 2, TABS[index], () -> openTab(index));
            nav.kind = Kind.NAVIGATION;
            nav.iconId = index == 13 ? 5 : index == 12 ? 1 : index == 11 ? 14 : index == 10 ? 13 : index == 9 ? 12 : index == 8 ? 0 : index;
            nav.selected = () -> tab == index;
            addRenderableWidget(nav);
        }
        var close = new PanelButton(px + pw - 32, py + (header - 22) / 2, 22, 22, "关闭", this::onClose);
        close.kind = Kind.CLOSE;
        addRenderableWidget(close);
        switch (tab) {
            case 0 -> overview();
            case 1 -> effects();
            case 3 -> bindings();
            case 4 -> announcements();
            case 5 -> detection();
            case 7 -> remastered();
            case 8 -> freeBar();
            case 10 -> bedEffects();
            case 11 -> trails();
            case 12 -> blades();
            case 13 -> impacts();
            default -> { }
        }
        int limit = Math.max(0, contentHeight - (bottom - by));
        if (scroll > limit) {
            int offset = scroll - limit;
            for (var child : children()) {
                if (child instanceof PanelButton b && b.clipped) b.setY(b.getY() + offset);
                if (child instanceof ValueSlider v) v.setY(v.getY() + offset);
            }
            scroll = limit;
        }
    }

    private void label(int y, String text, int color) { labels.add(new Label(y, text, color, false)); }
    private void paragraph(int y, String text) { labels.add(new Label(y, text, MUTED, true)); }

    private PanelButton button(int x, int y, int w, int h, String title, Runnable action) {
        PanelButton button = new PanelButton(bx + x, by + y - scroll, w, h, title, action);
        button.clipped = true;
        addRenderableWidget(button);
        return button;
    }

    private PanelButton toggle(int x, int y, int w, String title, BooleanSupplier getter, Runnable change) {
        PanelButton button = button(x, y, w, 28, title, () -> { change.run(); save(); rebuild(); });
        button.kind = Kind.TOGGLE;
        button.selected = getter;
        button.setMessage(Component.literal(title + (getter.getAsBoolean() ? "，开启" : "，关闭")));
        return button;
    }

    private void save() {
        boolean ok = config().save();
        status = ok ? "已保存" : "保存失败，请检查配置权限";
        statusColor = ok ? CYAN : 0xFFFF8D94;
    }

    private void overview() {
        var current = config().currentFinish();
        boolean compact = ph < 310;
        bannerHeight = compact ? 64 : 94;
        bannerTitle = config().finishRandom ? "混合随机" : current.isShader() ? current.shader().title : current.original().title;
        bannerDetail = config().finishRandom ? "随机池已选 " + config().selectedFinishes().size() + " 套"
                : (current.isShader() ? "着色器特效" : "原版特效") + "  ·  单选播放";
        var pick = button(12, bannerHeight - 27, 68, 20, "选择特效", () -> openTab(1));
        pick.kind = Kind.PRIMARY;
        if (minecraft.level != null && minecraft.player != null) {
            button(86, bannerHeight - 27, 58, 20, "预览", () -> {
                minecraft.setScreen(null);
                current.preview(minecraft);
            }).setTooltip(Tooltip.create(Component.literal("关闭面板并预览 " + current.title())));
        }
        int top = bannerHeight + (compact ? 6 : 12);
        int step = compact ? 32 : 45;
        var effect = toggle(0, top, bw, "击杀特效", () -> config().effectsEnabled, () -> {
            config().effectsEnabled = !config().effectsEnabled;
            if (!config().effectsEnabled) { AuroraClient.EFFECTS.clear(); AuroraClient.REMASTERS.clear(); }
        });
        effect.item = new ItemStack((current.isShader() ? current.shader().audio : current.original()).icon);
        effect.subtitle = config().playersOnly ? "仅对玩家生效" : "对玩家与生物生效";
        var announce = toggle(0, top + step, bw, "击杀播报", () -> config().announcementEnabled, () -> {
            config().announcementEnabled = !config().announcementEnabled;
            if (!config().announcementEnabled) AuroraClient.ANNOUNCEMENTS.clear(minecraft);
        });
        announce.item = new ItemStack(Items.GOAT_HORN);
        announce.subtitle = (config().announcementRandomStyle ? "随机样式" : config().announcementStyle().title)
                + (config().announcementSoundEnabled ? "  ·  音量 " + Math.round(config().announcementVolume * 100) + "%" : "  ·  静音");
        for (var row : List.of(effect, announce)) row.setHeight(step - 1);
        int y = top + 2 * step + (compact ? 8 : 16);
        keyButton(0, y, bw - 95, 24, bw < 250 ? "面板" : "面板按键", InputRouter.name(config().menuKey, config().menuMouse).getString(),
                () -> openTab(3));
        button(bw - 90, y, 90, 24, "恢复全部默认", () -> {
            AuroraClient.config = new CombatConfig();
            save(); rebuild();
        }).kind = Kind.QUIET;
        paragraph(y + 34, "也可从主菜单或 Esc 菜单右上角的「极光工坊」打开设置。");
        contentHeight = y + (bw < 265 ? 58 : 46);
    }

    private void announcements() {
        label(0, "播报样式", TEXT);
        toggle(0, 22, (bw - 8) / 2, "击杀播报", () -> config().announcementEnabled, () -> {
            config().announcementEnabled = !config().announcementEnabled;
            if (!config().announcementEnabled) { AuroraClient.ANNOUNCEMENTS.clear(minecraft); }
        });
        toggle((bw + 8) / 2, 22, (bw - 8) / 2, "随机样式", () -> config().announcementRandomStyle,
                () -> config().announcementRandomStyle = !config().announcementRandomStyle);
        label(61, "实时预览    " + config().announcementStyle().title + (config().announcementRandomStyle ? "（随机已开）" : ""), MUTED);
        int gap = 6, columns = bw < 270 ? 2 : 3, cardWidth = (bw - gap * (columns - 1)) / columns;
        AnnouncementStyle[] styles = AnnouncementStyle.values();
        for (int i = 0; i < styles.length; i++) {
            AnnouncementStyle style = styles[i];
            PanelButton choice = button((i % columns) * (cardWidth + gap), 155 + (i / columns) * 31,
                    cardWidth, 25, style.title, () -> { config().announcementStyle = style.name(); config().announcementRandomStyle = false; save(); rebuild(); });
            choice.accent = 0xFF000000 | style.accent;
            choice.selected = () -> !config().announcementRandomStyle && config().announcementStyle() == style;
        }
        int afterStyles = 155 + ((styles.length + columns - 1) / columns) * 31 + 7 - 36;
        button(0, afterStyles + 36, bw, 29, "动态名号  /  " + config().announcementCallsign,
                () -> minecraft.setScreen(new AnnouncementCallsignScreen(this)));
        button(0, afterStyles + 72, bw, 29, "音效库  /  " + AnnouncementSounds.selectedTitle(config().announcementSound, config().selectedAnnouncementSounds().size()),
                () -> minecraft.setScreen(new AnnouncementSoundScreen(this)));
        int half = (bw - 8) / 2;
        button(0, afterStyles + 110, half, 29, "拖动调整位置 / 大小", () -> minecraft.setScreen(new AnnouncementLayoutScreen(this)));
        PanelButton preview = button(half + 8, afterStyles + 110, half, 29, minecraft.level == null ? "进入世界后预览动画" : "弹出动画 + 声音预览", () -> {
            minecraft.setScreen(null); AuroraClient.ANNOUNCEMENTS.preview(minecraft);
        });
        preview.active = minecraft.level != null && minecraft.player != null;
        slider(afterStyles + 153, "播报独立音量", () -> config().announcementVolume, v -> config().announcementVolume = v, 0, 1, "%");
        slider(afterStyles + 189, "播报框大小", () -> config().announcementScale, v -> config().announcementScale = v, .55, 2, "%");
        timing(afterStyles + 225,"显示时长",(int)Math.round(config().announcementDuration*1000),config().announcementDurationMax,650,2500,(a,b)->{config().announcementDuration=a/1000.0;config().announcementDurationMax=b;});
        slider(afterStyles + 261, "水平位置", () -> config().announcementX, v -> config().announcementX = v, 0, 1, "%");
        slider(afterStyles + 297, "垂直位置", () -> config().announcementY, v -> config().announcementY = v, 0, 1, "%");
        toggle(0, afterStyles + 340, half, "播报音效", () -> config().announcementSoundEnabled, () -> {
            config().announcementSoundEnabled = !config().announcementSoundEnabled;
            if (!config().announcementSoundEnabled) { AuroraClient.ANNOUNCEMENTS.stopPreview(minecraft); }
        });
        toggle(half + 8, afterStyles + 340, half, "只对玩家", () -> config().announcementPlayersOnly,
                () -> config().announcementPlayersOnly = !config().announcementPlayersOnly);
        paragraph(afterStyles + 381, "独立于场景特效。新增 8 种奔放动态名号，扫光、展开、弹壳、碎片与框内装饰持续动画；随机框体每次击杀只抽一次。2.5 秒内连杀会升级播报，音效还受游戏主音量与“玩家”音量控制。");
        contentHeight = afterStyles + 455;
    }

    private void chooseFinish(FinishChoice choice) {
        config().sanitize(); config().finishChoice = choice.id();
        if (config().finishRandom) {
            if (config().finishPool.contains(choice.id())) { config().finishPool.remove(choice.id()); }
            else { config().finishPool.add(choice.id()); }
        }
        save(); rebuild();
    }
    private int listW,stageX,stageW;
    private long sampleStart;
    private String sampleKey="";
    private int entryX=-1,entryY;
    private boolean hoverPreview;
    private FinishChoice live;
    private void split(){
        listW=(bw-12)*54/100;
        stageX=bx+listW+12;
        stageW=bx+bw-stageX;
    }
    private PanelButton pinned(int y,String title,Runnable action){
        var b=button(stageX-bx,y+scroll,stageW,21,title,action);
        b.clipped=false;
        return b;
    }
    private void effects(){
        split();
        var cfg=config();
        int half=(listW-4)/2;
        button(0,0,half,21,"单选",()->{cfg.finishRandom=false;save();rebuild();}).kind=cfg.finishRandom?Kind.ACTION:Kind.PRIMARY;
        button(half+4,0,half,21,"随机 "+cfg.selectedFinishes().size(),()->{cfg.finishRandom=true;save();rebuild();}).kind=cfg.finishRandom?Kind.PRIMARY:Kind.ACTION;
        button(0,24,half,20,"全选",()->{cfg.finishPool=new ArrayList<>(FinishChoice.ALL.stream().map(FinishChoice::id).toList());cfg.finishRandom=true;save();rebuild();});
        button(half+4,24,half,20,"清空",()->{cfg.finishPool.clear();cfg.finishRandom=true;save();rebuild();});
        int cols=Math.max(1,listW/68),w=(listW+3)/cols-3;
        var pool=cfg.selectedFinishes();
        int y=51;
        for(int group=0;group<4;group++){
            final int g=group;
            var options=FinishChoice.ALL.stream().filter(c->(!c.isShader()?3:c.shader().actor()?0:c.shader().size>0?1:2)==g).toList();
            label(y,new String[]{"角色终结","光效","黑洞","原版"}[g]+"  /  "+options.size(),CYAN);
            y+=15;
            for(int i=0;i<options.size();i++){
                var choice=options.get(i);
                var b=button(i%cols*(w+3),y+i/cols*23,w,20,choice.name(),()->{stopLive();chooseFinish(choice);});
                b.finish=choice;
                b.kind=(cfg.finishRandom?pool.contains(choice):cfg.currentFinish().equals(choice))?Kind.PRIMARY:Kind.ACTION;
            }
            y+=Math.ceilDiv(options.size(),cols)*23+7;
        }
        int h=bottom-by;
        pinned(h-46,"重新播放",()->{stopLive();sampleStart=System.nanoTime();rebuild();});
        pinned(h-22,"特效参数",()->openTab(7));
        contentHeight=y;
    }
    private void stopLive(){
        LrBlade.preview(-1);
        if(live!=null){AuroraClient.EFFECTS.stopMenu();live=null;}
    }
    @Override public void removed(){
        stopLive();
        dev.codex.middleclickpearl.remaster.RemasterRenderer.releasePreview();
        super.removed();
    }

    private void stage(GuiGraphics c,int mx,int my){
        boolean kill=tab==1;
        var choice=config().currentFinish();
        var cfg=currentTrail();
        int trail=cfg.shaderTrail?cfg.ribbon:cfg.trailItem+8;
        if(hoverPreview)for(var child:children())if(child instanceof PanelButton b && b.isMouseOver(mx,my)){
            if(b.finish!=null)choice=b.finish;
            if(b.trailId>=0)trail=b.trailId;
        }
        if(kill){
            if(live!=null && !live.equals(choice))stopLive();
            if(!choice.isShader() && minecraft.player!=null)live=choice;
        }
        String key=kill?choice.id():trailPage+"/"+trail;
        if(!key.equals(sampleKey)){sampleStart=System.nanoTime();sampleKey=key;}
        float seconds=(System.nanoTime()-sampleStart)/1e9f;
        int x=stageX,w=stageW,area=bottom-by, y=by+25;
        int h=Math.min(w,area-(kill?(minecraft.level!=null&&!config().currentFinish().isShader()?98:74):56));
        var items=dev.codex.middleclickpearl.effect.RodTrail.ITEMS;
        String title=kill?choice.name():trail<8?dev.codex.middleclickpearl.effect.LightTrail.STYLES[trail]:items[trail-8].getName().getString();
        c.drawString(font,fit(font,title,w),x,by+6,TEXT,false);
        String type=kill?live!=null?"实景":!choice.isShader()?"原版":choice.shader().actor()?"角色终结":"着色器":trail<8?"着色器":"原版";
        if(font.width(title+type)+10<w)c.drawString(font,type,x+w-font.width(type),by+6,CYAN,false);
        c.enableScissor(x,y,x+w,y+h);
        if(live!=null){
            if(!AuroraClient.EFFECTS.menuActive())AuroraClient.EFFECTS.menuPreview(minecraft,live.original());
            drawWorldSample(c,x,y,w,h,width,height);
        }else if(kill && !choice.isShader()){
            surface(c,x,y,w,h,NAV);
            c.drawString(font,"进入世界预览",x+6,y+h/2,MUTED,false);
        }else if(kill || trail<8){
            dev.codex.middleclickpearl.remaster.RemasterRenderer.sample(c,x,y,w,h,seconds,kill?choice.shader():null,kill?null:cfg,trail);
        }else{
            surface(c,x,y,w,h,NAV);
            var stack=items[trail-8].getDefaultInstance();
            var matrix=c.pose();
            float head=seconds%2.5f*.56f;
            for(int i=0;i<32;i++){
                float t=head-(float)(i*cfg.trailSpacing*.10);
                float life=1-i*25f/cfg.trailLife;
                if(t<0 || t>1 || life<=0)continue;
                matrix.pushMatrix();
                matrix.translate(x+10+(w-20)*t,y+h*(.7f-.42f*(float)Math.sin(t*Math.PI)));
                if(cfg.trailSpin)matrix.rotate(i*.14f);
                float scale=(float)cfg.trailSize*3*life*(2-life);
                matrix.scale(scale,scale);
                c.renderItem(stack,-8,-8);
                matrix.popMatrix();
            }
        }
        c.disableScissor();
        int end=bottom-(kill?(minecraft.level!=null&&!config().currentFinish().isShader()?72:48):24);
        int lineY=y+h+7;
        String detail=kill?choice.description():"悬停预览，点击选择";
        for(var line:font.split(Component.literal(detail),w)){
            if(lineY+10>end)break;
            c.drawString(font,line,x,lineY,MUTED,false);
            lineY+=11;
        }
    }

    private void detection() {
        label(0, "适配竞技场、虚空与服务器自定义死亡。", TEXT);
        paragraph(25, "目标离开视野后继续保留攻击归属，结合死亡事件、服务器结果和竞技场状态变化识别。场景特效与播报共用这套判定。");
        toggle(0, 78, bw, "服务器击杀消息识别", () -> config().serverKillMessages,
                () -> config().serverKillMessages = !config().serverKillMessages);
        paragraph(117, "识别服务器系统消息、标题、副标题和动作栏中的常见中英文击杀结果；不监听玩家聊天。支持虚空结果到达时目标已经消失的情况。");
        toggle(0, 173, bw, "竞技场补判（含虚空）", () -> config().arenaCompatibility,
                () -> config().arenaCompatibility = !config().arenaCompatibility);
        paragraph(214, "补判回血传送、连续坠落后离场 / 回场，以及胜利提示后唯一对手的离场 / 回场。单纯消失、传送、回血或仅显示胜利不算击杀。推断可能误判，生存服可关闭。");
        toggle(0, 280, bw, "严格归属", () -> config().strictAttribution,
                () -> config().strictAttribution = !config().strictAttribution);
        paragraph(320, config().strictAttribution ? "严格归属已开启：竞技场补判暂停，仅接受服务器明确归属的伤害 / 击杀结果。"
                : "当前允许竞技场推断与最近攻击补判；服务器确认其他人补刀后会取消本次归属。");
        timing(371,"归属保留时间",(int)Math.round(config().killWindow*1000),config().killWindowMax,6000,60000,(a,b)->{config().killWindow=a/1000.0;config().killWindowMax=b;});
        paragraph(412, "默认 15 秒，适合击退后落入虚空。增加时间有助于较慢的掉落；过长可能把更早的攻击带入后续死亡。虚空特效尽量在交战位置展示。");
        button(0, 473, bw, 29, "复制最近判定记录", () -> {
            minecraft.keyboardHandler.setClipboard(AuroraClient.KILLS.diagnostics());
            status = "已复制记录"; statusColor = CYAN;
        });
        paragraph(519, "特殊插件若不发送可识别结果，且没有上述状态变化，纯客户端无法保证识别。记录仅保存在本机，便于排查遗漏与误判。");
        label(582, "特殊竞技场状态补判（严格模式下不启用）", TEXT);
        toggle(0, 612, bw, "交战后进入观察者", () -> config().arenaSpectatorKills, () -> config().arenaSpectatorKills = !config().arenaSpectatorKills);
        toggle(0, 648, bw, "交战后无药水隐身", () -> config().arenaInvisibleKills, () -> config().arenaInvisibleKills = !config().arenaInvisibleKills);
        toggle(0, 684, bw, "交战后近距隐藏 / 消失", () -> config().arenaVanishKills, () -> config().arenaVanishKills = !config().arenaVanishKills);
        toggle(0, 720, bw, "交战后远距回场 / 瞬移", () -> config().arenaTeleportKills, () -> config().arenaTeleportKills = !config().arenaTeleportKills);
        timing(762,"状态补判交战窗口",(int)Math.round(config().arenaSignalWindow*1000),config().arenaSignalWindowMax,1000,6000,(a,b)->{config().arenaSignalWindow=a/1000.0;config().arenaSignalWindowMax=b;});
        slider(798, "远距瞬移距离", () -> config().arenaTeleportDistance, v -> config().arenaTeleportDistance = v, 8, 64, "格");
        timing(838,"状态稳定等待",config().arenaSignalDelay,config().arenaSignalDelayMax,100,1000,(a,b)->{config().arenaSignalDelay=a;config().arenaSignalDelayMax=b;});
        paragraph(882, "新补判要求近期确认伤害或低血量；隐身 / 隐藏 / 远距回场还要求唯一交战对手。排除已观察到的珍珠、紫颂果与药水隐身。插件主动隐身或管理员传送仍可能误判，可分别关闭；严格模式只接受明确归属。");
        contentHeight = 990;
    }

    private void keyButton(int x, int y, int w, int h, String label, String key, Runnable action) {
        var control = button(x, y, w, h, label, action);
        control.kind = Kind.KEY;
        control.detail = key;
        control.setMessage(Component.literal(label + "  /  " + key));
    }

    private int trailPage;
    private dev.codex.middleclickpearl.config.CombatConfig.Trail currentTrail() {
        return switch(trailPage) {
            case 1 -> config().snowTrail;
            case 2 -> config().eggTrail;
            default -> config().rodTrail;
        };
    }

    private static final String[] HITS={"三道抓痕","交叉斩","冲击环","碎镜","雷脉","星芒","月牙","瞄准锁定","樱花印"};
    private int bedSample=-1,bladeSample=-1;
    private void detailPanel(GuiGraphics c,int mx,int my){
        var cfg=config();
        int id=tab==13?cfg.impactStyle:tab==12?(bladeSample<0?cfg.bladeModel:bladeSample):bedSample<0?Math.max(0,cfg.bedStyle):bedSample;
        if(hoverPreview)for(var child:children())if(child instanceof PanelButton b && b.option>=0 && b.active && b.isMouseOver(mx,my))id=b.option;
        String key=tab+"/"+id;
        if(!key.equals(sampleKey)){sampleKey=key;sampleStart=System.nanoTime();}
        int x=stageX,y=by+24,w=stageW,h=Math.min(w,bottom-y-30);
        float seconds=(System.nanoTime()-sampleStart)*1e-9f;
        String title=tab==13?HITS[id]:tab==12?LrBlade.NAMES[id-3]:BedEffects.STYLES[id].title;
        c.drawString(font,fit(font,title,w),x,by+6,CYAN,false);
        surface(c,x,y,w,h,NAV);
        c.enableScissor(x,y,x+w,y+h);
        if(tab==12){
            if(minecraft.player!=null && minecraft.options.getCameraType().isFirstPerson() && LrBlade.available(id)){
                LrBlade.preview(id);
                int hh=Math.min(h,w*height/width);
                drawBladeSample(c,x,y+(h-hh)/2,w,hh);
            }else{
                LrBlade.preview(-1);
                c.drawString(font,fit(font,LrBlade.available(id)?"进入第一人称预览":"资源不可用",w-8),x+4,y+h/2,MUTED,false);
            }
        }else if(tab==10 && id==0){
            int cycle=(int)(seconds*20);
            if(minecraft.player!=null){
                if(cycle/30!=boltCycle){
                    boltCycle=cycle/30;
                    var camera=minecraft.gameRenderer.getMainCamera();
                    AuroraClient.EFFECTS.bedLightning(minecraft.level,camera.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(camera.xRot(),camera.yRot()).scale(7)).add(0,-2.4,0));
                }
                drawWorldSample(c,x,y,w,h,width,height);
            }else c.drawString(font,"进入世界预览",x+6,y+h/2,MUTED,false);
        }else{
            boltCycle=-1;
            dev.codex.middleclickpearl.remaster.RemasterRenderer.detail(c,x+(w-h)/2,y,h,seconds,tab==10?BedEffects.STYLES[id]:null,id);
        }
        c.disableScissor();
        if(bottom-y-h>44)c.drawString(font,fit(font,tab==10?BedEffects.STYLES[id].detail:"悬停预览，点击选择",w),x,y+h+7,MUTED,false);
    }
    private int boltCycle=-1;
    private void previewControls(){
        split();
        pinned(bottom-by-22,"重新播放",()->{
            sampleStart=System.nanoTime();boltCycle=-1;
            if(tab==12)LrBlade.inspect();
        });
    }
    private void impacts(){
        previewControls();
        var cfg=config();
        int half=(listW-4)/2;
        toggle(0,0,half,"击中特效",()->cfg.impactEnabled,()->cfg.impactEnabled=!cfg.impactEnabled);
        toggle(half+4,0,half,"仅玩家",()->cfg.impactPlayersOnly,()->cfg.impactPlayersOnly=!cfg.impactPlayersOnly);
        int cols=listW>=168?3:2,w=(listW+4)/cols-4;
        for(int i=0;i<HITS.length;i++){
            int id=i;
            var b=button(i%cols*(w+4),36+i/cols*26,w,23,HITS[i],()->{cfg.impactStyle=id;save();rebuild();});
            b.option=i;b.kind=cfg.impactStyle==i?Kind.PRIMARY:Kind.ACTION;
        }
        int y=40+Math.ceilDiv(HITS.length,cols)*26;
        label(y,"颜色",CYAN);
        String[] colors={"猩红","冰蓝","紫电","琥珀"};
        for(int i=0;i<4;i++){
            int id=i;
            button(i%2*(half+4),y+15+i/2*25,half,22,colors[i],()->{cfg.impactColor=id;sampleStart=System.nanoTime();save();rebuild();}).kind=cfg.impactColor==i?Kind.PRIMARY:Kind.ACTION;
        }
        slider(y+70,"特效大小",()->cfg.impactSize,v->cfg.impactSize=v,.5,1.6,"×");
        slider(y+103,"持续时间",()->cfg.impactDuration,v->cfg.impactDuration=v,.15,.8," 秒");
        contentHeight=y+135;
    }
    private boolean editBladePool;
    private void blades(){
        previewControls();
        var cfg=config();
        int half=(listW-4)/2;
        toggle(0,0,half,"启用刀皮",()->cfg.bladeEnabled,()->cfg.bladeEnabled=!cfg.bladeEnabled);
        button(half+4,0,half,28,(editBladePool?"完成多选":"轮换多选")+" / "+cfg.bladePool.size(),()->{editBladePool=!editBladePool;rebuild();}).kind=editBladePool?Kind.PRIMARY:Kind.ACTION;
        int y=36;
        String[] groups={"瓦","Apex","三角洲"};
        int[][] models={{17,18,19,20,21,22},{23,24,25,26},{16,5,6,7,8,9,10,11,12,13,14,15}};
        for(int g=0;g<groups.length;g++){
            label(y,groups[g]+"  /  "+models[g].length,CYAN);y+=15;
            int cols=listW>=236?3:listW>=132?2:1,w=(listW+3)/cols-3;
            for(int i=0;i<models[g].length;i++){
                int id=models[g][i],rank=cfg.bladePool.indexOf(id);
                String name=(editBladePool && rank>=0?(rank+1)+" · ":"")+LrBlade.NAMES[id-3];
                var b=button(i%cols*(w+3),y+i/cols*24,w,21,name,()->{
                    bladeSample=id;
                    if(editBladePool){if(rank<0)cfg.bladePool.add(id);else cfg.bladePool.remove(rank);}
                    else cfg.bladeModel=id;
                    save();rebuild();
                });
                b.option=id;b.kind=(editBladePool?rank>=0:cfg.bladeModel==id)?Kind.PRIMARY:Kind.ACTION;
                b.active=LrBlade.available(id)||editBladePool&&rank>=0;
            }
            y+=Math.ceilDiv(models[g].length,cols)*24+6;
        }
        toggle(0,y,listW,"行走与疾跑动作",()->cfg.bladeIdle,()->cfg.bladeIdle=!cfg.bladeIdle);
        toggle(0,y+32,listW,"连点不打断挥刀",()->cfg.bladeUninterrupted,()->cfg.bladeUninterrupted=!cfg.bladeUninterrupted);
        keyButton(0,y+64,listW,28,"检视按键",cfg.inspectKey<0?"未绑定":InputRouter.name(cfg.inspectKey,cfg.inspectMouse).getString(),()->bindingTarget=9);
        keyButton(0,y+96,listW,28,"轮换按键",cfg.cycleKey<0?"未绑定":InputRouter.name(cfg.cycleKey,cfg.cycleMouse).getString(),()->bindingTarget=-2);
        String[] moves={"原包三段连击","原包第一段","原包第二段","原包第三段"};
        button(0,y+128,listW,27,"挥刀动作 / "+moves[cfg.bladeAction],()->{cfg.bladeAction=(cfg.bladeAction+1)%4;save();rebuild();});
        slider(y+160,"刀皮音量",()->cfg.bladeVolume,v->cfg.bladeVolume=v,0,1,"");
        slider(y+193,"模型大小",()->cfg.bladeSize,v->cfg.bladeSize=v,.65,1.35,"×");
        slider(y+226,"左右偏移",()->cfg.bladeX,v->cfg.bladeX=v,-.16,.16,"");
        slider(y+259,"上下偏移",()->cfg.bladeY,v->cfg.bladeY=v,-.15,.15,"");
        button(0,y+292,listW,28,"重置位置与大小",()->{cfg.bladeX=cfg.bladeY=0;cfg.bladeSize=1;save();rebuild();});
        contentHeight=y+326;
    }

    private void trails(){
        split();
        var cfg=currentTrail();
        String[] names={"鱼竿","雪球","鸡蛋"};
        int w=(listW-6)/3;
        for(int i=0;i<3;i++){
            int id=i;
            button(i*(w+3),0,w,21,names[i],()->{trailPage=id;scroll=0;rebuild();}).kind=trailPage==id?Kind.PRIMARY:Kind.ACTION;
        }
        toggle(0,25,listW,names[trailPage]+"拖尾",()->cfg.trailEnabled,()->cfg.trailEnabled=!cfg.trailEnabled);
        var items=dev.codex.middleclickpearl.effect.RodTrail.ITEMS;
        var shaders=dev.codex.middleclickpearl.effect.LightTrail.STYLES;
        int cols=Math.max(1,listW/78);
        w=(listW+3)/cols-3;
        int y=60;
        for(int j=0;j<2;j++){
            boolean light=j==0;
            int count=light?shaders.length:items.length;
            label(y,(light?"着色器":"原版物品")+"  /  "+count,CYAN);
            y+=15;
            for(int i=0;i<count;i++){
                int id=i;
                var b=button(i%cols*(w+3),y+i/cols*24,w,21,light?shaders[i]:items[i].getName().getString(),()->{
                    cfg.shaderTrail=light;
                    if(light)cfg.ribbon=id;else cfg.trailItem=id;
                    save();rebuild();
                });
                b.trailId=light?i:8+i;
                b.kind=cfg.shaderTrail==light && (light?cfg.ribbon:cfg.trailItem)==id?Kind.PRIMARY:Kind.ACTION;
            }
            y+=Math.ceilDiv(count,cols)*24+8;
        }
        toggle(0,y,listW,cfg.shaderTrail?"流动动画":"物品旋转",()->cfg.trailSpin,()->cfg.trailSpin=!cfg.trailSpin);
        addRenderableWidget(new ValueSlider(bx,by+y+33-scroll,listW,cfg.shaderTrail?"光带宽度":"物品大小",cfg.trailSize,v->cfg.trailSize=v,.12,.65," 格"));
        addRenderableWidget(new ValueSlider(bx,by+y+66-scroll,listW,cfg.shaderTrail?"纹理间距":"轨迹间距",cfg.trailSpacing,v->cfg.trailSpacing=v,.2,1.2," 格"));
        button(0,y+99,listW,25,"保留时间  "+cfg.trailLife+"–"+cfg.trailLifeMax+" ms",()->
            minecraft.setScreen(new IntervalSettingScreen(this,"保留时间",cfg.trailLife,cfg.trailLifeMax,200,1250,(a,b)->{cfg.trailLife=a;cfg.trailLifeMax=b;})));
        pinned(bottom-by-22,"重新播放",()->sampleStart=System.nanoTime());
        contentHeight=y+130;
    }

    private void bedEffects(){
        previewControls();
        var cfg=config();
        toggle(0,0,listW,"挖床特效",()->cfg.bedEnabled,()->cfg.bedEnabled=!cfg.bedEnabled);
        String[] modes={"单选","随机","顺序"};
        int w=(listW-6)/3;
        for(int i=0;i<3;i++){
            int mode=i;
            button(i*(w+3),34,w,22,modes[i],()->{
                cfg.bedSequential=mode==2;
                if(mode==1)cfg.bedStyle=-1;
                else cfg.bedStyle=Math.max(0,bedSample>=0?bedSample:cfg.bedStyle);
                AuroraClient.BEDS.resetOrder();save();rebuild();
            }).kind=(cfg.bedSequential?2:cfg.bedStyle<0?1:0)==i?Kind.PRIMARY:Kind.ACTION;
        }
        for(var style:BedEffects.STYLES){
            int i=style.ordinal(),rank=cfg.bedPool.indexOf(i);
            var b=button(0,62+i*25,listW,22,(cfg.bedSequential&&rank>=0?(rank+1)+" · ":"")+style.title,()->{
                bedSample=i;
                if(cfg.bedSequential){
                    if(rank<0)cfg.bedPool.add(i);else cfg.bedPool.remove(rank);
                    AuroraClient.BEDS.resetOrder();
                }else cfg.bedStyle=i;
                save();rebuild();
            });
            b.option=i;b.kind=(cfg.bedSequential?rank>=0:cfg.bedStyle==i)?Kind.PRIMARY:Kind.ACTION;
        }
        if(cfg.bedSequential)label(193,cfg.bedPool.isEmpty()?"请先选择特效":"按勾选顺序循环",CYAN);
        String[] sounds={"末影龙咆哮","凋灵死亡","跟随特效","关闭"};
        button(0,211,listW,25,"音效 / "+sounds[cfg.bedSound],()->{cfg.bedSound=(cfg.bedSound+1)%4;save();rebuild();});
        slider(242,"原版音效音量",()->cfg.bedVolume,v->cfg.bedVolume=v,0,1,"%");
        contentHeight=278;
    }

    private void bindings() {
        paragraph(1,"点击按键后按下新键，Esc 取消。自由快捷格在「自由快捷栏」单独设置。");
        var cfg=config();
        int step=ph<310?30:37;
        keyButton(0,46,bw,step-3,"打开设置",InputRouter.name(cfg.menuKey,cfg.menuMouse).getString(),()->bindingTarget=1);
        keyButton(0,46+step,bw,step-3,"刀皮检视",InputRouter.name(cfg.inspectKey,cfg.inspectMouse).getString(),()->bindingTarget=9);
        keyButton(0,46+step*2,bw,step-3,"刀皮轮换",InputRouter.name(cfg.cycleKey,cfg.cycleMouse).getString(),()->bindingTarget=-2);
        int y=35+step*3;
        button(0, y + 38, 104, 25, "恢复默认按键", () -> {
            cfg.menuKey=GLFW.GLFW_KEY_RIGHT_SHIFT; cfg.menuMouse=false;
            cfg.inspectKey=GLFW.GLFW_KEY_H; cfg.inspectMouse=false;
            cfg.cycleKey=GLFW.GLFW_KEY_K; cfg.cycleMouse=false;
            for (var cell : config().freeBar.cells) {
                if (config().conflicts(0,cell.key,cell.mouse)) cell.key = -1;
            }
            save(); rebuild();
        });
        contentHeight = y + 67;
    }

    void focusCell(dev.codex.middleclickpearl.config.FreeBarSettings.Cell cell) {
        int i = config().freeBar.cells.indexOf(cell);
        scroll = Math.max(0, 152 + (config().freeBar.showInventory ? 0 : 35) + i * 36 - (bottom - by) / 2);
        status = "快捷格 " + (i+1);
        rebuild();
    }

    private void freeBar() {
        var bar = config().freeBar;
        int half = (bw-6)/2;
        toggle(0,0,half,"启用快捷格",()->bar.enabled,()->bar.enabled=!bar.enabled);
        toggle(half+6,0,half,"显示背包界面",()->bar.showInventory,()->bar.showInventory=!bar.showInventory);
        int offset = bar.showInventory ? 0 : 35;
        if (!bar.showInventory) toggle(0,35,bw,"交换期间暂停移动",()->bar.pauseMovement,()->bar.pauseMovement=!bar.pauseMovement);
        timing(35+offset,"交换等待",bar.delay,bar.delayMax,50,2000,(a,b)->{bar.delay=a;bar.delayMax=b;});
        button(0,69+offset,half,28,"＋ 添加快捷格",()->minecraft.setScreen(new InventoryItemPicker(this,false,id->{
            var s = new dev.codex.middleclickpearl.config.FreeBarSettings.Cell();
            s.item = id;
            int i = bar.cells.size();
            s.x = .1 + i%9 * .1;
            s.y = .71 - i/9 * .17;
            bar.cells.add(s);
            bar.enabled = true;
            save();
            scroll = Math.max(0, 186 + offset + i*36 - (bottom-by));
        }))).active = bar.cells.size()<27;
        button(half+6,69+offset,half,28,"编辑布局",()->minecraft.setScreen(new FreeBarLayout(this))).kind = Kind.PRIMARY;
        label(111+offset,"快捷格   " + bar.cells.size() + " / 27",CYAN);
        if (bar.cells.isEmpty()) paragraph(135+offset,"添加物品后，点击按键进行绑定。编辑布局时可单独拖动每个格子，滚轮调大小。");
        int y = 133+offset;
        for(int i=0;i<bar.cells.size();i++,y+=36) {
            var s = bar.cells.get(i);
            int target = 10+i, keyW = Math.min(86,bw/4), itemW = bw-keyW-86;
            button(0,y,itemW,28,(i+1)+"  "+dev.codex.middleclickpearl.inventory.ItemGroup.title(s.item),
                ()->minecraft.setScreen(new InventoryItemPicker(this,false,id->{s.item=id;save();})));
            button(itemW+4,y,keyW,28,s.name(),()->bindingTarget=target).kind=Kind.PRIMARY;
            button(itemW+keyW+8,y,40,28,s.size+" px",()->minecraft.setScreen(
                new NumberSettingScreen(this,"格子大小（16–64 px）",s.size,16,64,true,v->s.size=(int)v)));
            button(bw-34,y,34,28,"删除",()->{bar.cells.remove(s);save();rebuild();});
        }
        if (bar.cells.isEmpty()) y+=50;
        paragraph(y+8,"再次按快捷键或切换原快捷栏即可放回。取出与放回共用等待时间。绑定 T 会占用聊天键。");
        contentHeight=y+72;
    }

    private void remastered() {
        int half = (bw - 8) / 2;
        toggle(0,0,half,"只对玩家",()->config().playersOnly,()->config().playersOnly=!config().playersOnly);
        toggle(half+8,0,half,"隐藏原尸体",()->config().hideCorpse,()->config().hideCorpse=!config().hideCorpse);
        label(40, "原版特效参数", TEXT);
        slider(66, "粒子强度（0% 关闭）", () -> config().intensity, v -> config().intensity = v, 0, 1.6, "%");
        durationRange(102,"原版动画时长",config().duration,config().durationMaxPercent,180,(a,b)->{config().duration=a/100.0;config().durationMaxPercent=b;});
        label(152, "着色器特效参数", TEXT);
        slider(178, "模型大小", () -> config().remasterScale, v -> config().remasterScale = v, .6, 1.4, "%");
        durationRange(214,"着色器动画时长",config().remasterDuration,config().remasterDurationMaxPercent,160,(a,b)->{config().remasterDuration=a/100.0;config().remasterDurationMaxPercent=b;});
        slider(250, "材质亮度 / 不透明度", () -> config().remasterBrightness, v -> config().remasterBrightness = v, .25, 1, "%");
        button(0, 290, bw, 28, "着色器同时最多播放 / " + config().remasterMaxActive + " 套", () -> {
            config().remasterMaxActive = config().remasterMaxActive % 3 + 1; save(); rebuild();
        });
        slider(330, "着色器显示距离", () -> config().remasterRange, v -> config().remasterRange = v, 16, 64, "格");
        button(0,370,bw,28,"返回击杀特效",()->openTab(1));
        String failure = dev.codex.middleclickpearl.remaster.RemasterRenderer.failure();
        if (failure != null) { paragraph(526, "着色器渲染已暂停：" + failure); }
        contentHeight = failure == null ? 545 : 605;
    }

    private void durationRange(int y,String title,double value,int high,int max,java.util.function.BiConsumer<Integer,Integer> change) {
        int low=(int)Math.round(value*100);
        int upper=Math.max(low,high);
        button(0,y,bw,27,title+"  /  "+low+"–"+upper+"%",()->
            minecraft.setScreen(new IntervalSettingScreen(this,title,low,upper,60,max,change,"%")));
    }

    private void timing(int y,String title,int low,int high,int min,int max,java.util.function.BiConsumer<Integer,Integer> change) {
        int upper=Math.max(low,high);
        button(0,y,bw,27,title+"  /  "+low+"–"+upper+" ms",()->
            minecraft.setScreen(new IntervalSettingScreen(this,title,low,upper,min,max,change)));
    }

    private void slider(int y, String title, DoubleSupplier value, DoubleConsumer setter, double min, double max, String unit) {
        addRenderableWidget(new ValueSlider(bx, by + y - scroll, tab>=10?listW:bw, title, value.getAsDouble(), setter, min, max, unit));
    }

    private void bind(int code, boolean mouse) {
        boolean conflict = config().conflicts(bindingTarget, code, mouse);
        var cells = config().freeBar.cells;
        for (int i = 0; i < cells.size(); i++) {
            var s = cells.get(i);
            if (i+10 != bindingTarget && s.key == code && s.mouse == mouse) conflict = true;
        }
        if ((bindingTarget >= 7 || bindingTarget == -2) && dev.codex.middleclickpearl.FreeBar.vanillaKey(minecraft,code,mouse)) {
            status = "请保留原快捷栏按键"; statusColor = 0xFFFFB977; return;
        }
        if (conflict) { status = "各功能不能使用同一按键，请换一个"; statusColor = 0xFFFFB977; return; }
        if (bindingTarget == -2) { config().cycleKey=code; config().cycleMouse=mouse; }
        else if (bindingTarget == 9) { config().inspectKey=code; config().inspectMouse=mouse; }
        else if (bindingTarget >= 10) {
            var cell = cells.get(bindingTarget-10);
            cell.key = code;
            cell.mouse = mouse;
        }
        else if (bindingTarget == 1) { config().menuKey = code; config().menuMouse = mouse; }
        bindingTarget = 0;
        save(); rebuild();
    }

    @Override public boolean keyPressed(KeyEvent input) {
        if (bindingTarget != 0) {
            if (input.key() == GLFW.GLFW_KEY_ESCAPE) { bindingTarget = 0; status = "已取消"; statusColor = MUTED; }
            else if (input.key() >= GLFW.GLFW_KEY_SPACE) { bind(input.key(), false); }
            return true;
        }
        return super.keyPressed(input);
    }

    @Override public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (bindingTarget != 0) { bind(click.button(), true); return true; }
        return super.mouseClicked(click, doubled);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (bindingTarget != 0) { return true; }
        if (x >= bx && x <= bx + bw + 8 && y >= by && y <= bottom) {
            int max = Math.max(0, contentHeight - (bottom - by));
            int next = Math.max(0, Math.min(max, scroll - (int) (vertical * 30)));
            if (next != scroll) { scroll = next; rebuild(); }
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override public void onClose() { bindingTarget = 0; save(); minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }

    @Override public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        pane(context, px, py, pw, ph);
        context.fill(px + sidebar - 1, py + 15, px + sidebar, py + ph - 15, LINE);
        int mid = py + header / 2;
        int brandX = px + (sidebar >= 100 ? 15 : 7);
        icon(context, 11, brandX, mid - 9, CYAN);
        text(context, font, "AURORA", brandX + 24, mid - 4, TEXT, sidebar >= 100 ? 1.25f : 1f);
        if (ph >= 310) context.drawString(font, "正式版 1.0.0", brandX, py + ph - 18, MUTED, false);
        text(context, font, TABS[tab], bx, mid - 6, TEXT, 1.5f);
        int statusX = px + pw - 44 - font.width(status);
        boolean statusFits = statusX >= bx + font.width(TABS[tab]) * 1.5 + 12;
        if (statusFits) {
            context.fill(statusX - 8, mid - 2, statusX - 4, mid + 2, statusColor == MUTED ? CYAN : statusColor);
            context.drawString(font, status, statusX, mid - 4, statusColor, false);
        }
        context.enableScissor(bx, by - 3, bx + bw + 1, bottom);
        if (tab == 0 && scroll < bannerHeight + 3) {
            int y = by - scroll;
            context.enableScissor(bx, y, bx + bw, y + bannerHeight);
            ribbon(context, bx, y, bw, bannerHeight);
            text(context, font, bannerTitle, bx + 13, y + (bannerHeight > 70 ? 14 : 5), TEXT, bannerHeight > 70 ? 2f : 1.5f);
            context.drawString(font, bannerDetail, bx + 13, y + (bannerHeight > 70 ? 39 : 22), 0xFFCAE4F4, false);
            context.disableScissor();
        }
        if(entryX==-1){entryX=mouseX;entryY=mouseY;}
        if(mouseX!=entryX || mouseY!=entryY)hoverPreview=true;
        if(tab==10 || tab==12 || tab==13)detailPanel(context,mouseX,mouseY);
        if(tab==1 || tab==11)stage(context,mouseX,mouseY);
        for (Label label : labels) {
            int y = by + label.y - scroll;
            if (label.wrap) {
                for (var line : font.split(Component.literal(label.text), bw)) {
                    context.drawString(font, line, bx, y, label.color, false);
                    y += 11;
                }
            } else { context.drawString(font, fit(font, label.text, bw), bx, y, label.color, false); }
        }
        if (tab == 4) {
            surface(context, bx, by + 76 - scroll, bw, 70, NAV);
            AnnouncementPainter.draw(context, font, config().announcementStyle(), bx + bw / 2f,
                    by + 109 - scroll, Math.min(1, (bw - 12) / (float) AnnouncementPainter.WIDTH),
                    "训练目标", 1, (System.nanoTime() / 50_000_000L) % 40, 60, false);
        }
        context.disableScissor();
        super.render(context, mouseX, mouseY, delta);
        int viewport = bottom - by;
        if (contentHeight > viewport) {
            int trackX = bx + (tab==1||tab>=10?listW:bw) + 5;
            context.fill(trackX, by, trackX + 2, bottom, LINE);
            int thumb = Math.max(18, viewport * viewport / contentHeight);
            int thumbY = by + scroll * (viewport - thumb) / Math.max(1, contentHeight - viewport);
            context.fill(trackX, thumbY, trackX + 2, thumbY + thumb, 0xFF7198A8);
        }
        if (!statusFits && bindingTarget == 0) {
            context.fill(px, py + ph - 22, px + pw, py + ph, NAV);
            context.drawString(font, status, px + 10, py + ph - 15, statusColor, false);
        }
        if (bindingTarget != 0) {
            surface(context, px, py, pw, ph, 0xF3091020);
            context.drawCenteredString(font,
                    switch (bindingTarget) {
                        case 1 -> "设置打开面板的按键";
                        case -2 -> "设置刀皮轮换按键";
                        case 9 -> "设置刀皮检视按键";
                        default -> "设置快捷格 " + (bindingTarget-9) + " 的按键";
                    }, width / 2, height / 2 - 27, CYAN);
            context.drawCenteredString(font, "按下键盘按键或鼠标按钮", width / 2, height / 2 - 3, TEXT);
            context.drawCenteredString(font, "Esc 取消", width / 2, height / 2 + 21, MUTED);
            if (statusColor == 0xFFFFB977) {
                context.drawCenteredString(font, status, width / 2, height / 2 + 42, statusColor);
            }
        }
    }

    private final class PanelButton extends AbstractWidget {
        final Runnable action;
        FinishChoice finish;
        int option=-1,trailId=-1;
        boolean clipped;
        BooleanSupplier selected = () -> false;
        Kind kind = Kind.ACTION;
        final String title;
        int iconId;
        ItemStack item;
        String subtitle, detail;
        int accent = CYAN;

        PanelButton(int x, int y, int w, int h, String title, Runnable action) {
            super(x, y, w, h, Component.literal(title));
            this.action = action;
            this.title = title;
        }

        @Override public void onClick(MouseButtonEvent click, boolean doubled) { action.run(); }
        @Override public boolean keyPressed(KeyEvent input) {
            if (active && isFocused() && (input.key() == GLFW.GLFW_KEY_ENTER
                    || input.key() == GLFW.GLFW_KEY_KP_ENTER || input.key() == GLFW.GLFW_KEY_SPACE)) {
                playDownSound(minecraft.getSoundManager()); action.run(); return true;
            }
            return false;
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput builder) {
            defaultButtonNarrationText(builder);
        }

        @Override public boolean isMouseOver(double x, double y) {
            return (!clipped || (y >= by - 3 && y < bottom)) && super.isMouseOver(x, y);
        }

        @Override protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
            if (clipped && (getY() >= bottom || getY() + getHeight() <= by - 3)) { return; }
            if (clipped) { context.enableScissor(bx, by - 3, bx + bw + 1, bottom); }
            boolean chosen = selected.getAsBoolean();
            boolean hover = active && (isMouseOver(mouseX, mouseY) || isFocused());
            int x = getX(), y = getY(), w = getWidth(), h = getHeight(), mid = y + h / 2;
            int color = !active ? MUTED : chosen ? accent : TEXT;
            int bg = !active ? 0xFF16212E : hover ? HOVER : chosen ? SELECT : TILE;
            switch (kind) {
                case NAVIGATION -> {
                    if (chosen || hover) surface(context, x, y, w, h, chosen ? SELECT : HOVER);
                    int left = x + (w < 80 ? 4 : 11);
                    int ink = chosen ? CYAN : hover ? TEXT : MUTED;
                    icon(context, iconId, left, mid - 4, ink);
                    context.drawString(font, title, left + (w < 80 ? 14 : 19), mid - 4, ink, false);
                }
                case CLOSE -> {
                    if (hover) surface(context, x, y, w, h, 0xFF693542);
                    icon(context, 9, x + (w - 9) / 2, mid - 4, hover ? TEXT : MUTED);
                }
                case TOGGLE -> {
                    if (item != null) {
                        if (hover) surface(context, x, y, w, h, TILE);
                        context.fill(x, y + h, x + w, y + h + 1, LINE);
                        context.renderItem(item, x + 8, mid - 8);
                        context.drawString(font, title, x + 34, mid - 11, TEXT, false);
                        context.drawString(font, fit(font, subtitle, w - 74), x + 34, mid + 3, MUTED, false);
                    } else {
                        surface(context, x, y, w, h, hover ? HOVER : TILE);
                        context.drawString(font, fit(font, title, w - 40), x + 8, mid - 4, TEXT, false);
                    }
                    toggleTrack(context, x + w - 30, mid - 5, chosen);
                }
                case CARD -> {
                    surface(context, x, y, w, h, bg);
                    context.renderItem(item, x + 7, mid - 8);
                    boolean tall = h >= 38 && w > 120;
                    int top = tall ? mid - 11 : mid - 4;
                    context.drawString(font, fit(font, title, w - 45), x + 29, top, config().finishRandom ? TEXT : color, false);
                    if (w >= 142) context.drawString(font, detail, x + w - 47, top, MUTED, false);
                    if (chosen) icon(context, 10, x + w - 15, top, accent);
                    if (tall) context.drawString(font, fit(font, subtitle, w - 37), x + 29, mid + 4, MUTED, false);
                }
                case KEY -> {
                    int cap = Math.min(w - 16, Math.max(24, font.width(detail) + 14));
                    surface(context, x, y, w, h, hover ? HOVER : TILE);
                    int left = w - cap < font.width(title) + 18 ? x + (w - cap) / 2 : x + w - cap - 6;
                    surface(context, left, mid - 9, cap, 18, NAV);
                    String key = fit(font, detail, cap - 6);
                    context.drawString(font, key, left + (cap - font.width(key)) / 2, mid - 4, CYAN, false);
                    if (left - x >= font.width(title) + 12) context.drawString(font, title, x + 8, mid - 4, TEXT, false);
                }
                default -> {
                    if (kind == Kind.PRIMARY && active) {
                        bg = hover ? 0xFFA3F5E4 : CYAN;
                        color = 0xFF092C2D;
                    } else if (kind == Kind.FILTER || kind == Kind.QUIET) {
                        if (!chosen && !hover) color = MUTED;
                        if (kind == Kind.FILTER && chosen) context.fill(x, y + h - 2, x + w, y + h, CYAN);
                        bg = hover ? TILE : 0;
                    }
                    if (bg != 0) surface(context, x, y, w, h, bg);
                    String value = fit(font, title, w - 10);
                    context.drawString(font, value, x + (w - font.width(value)) / 2, mid - 4, color, false);
                }
            }
            if (clipped) context.disableScissor();
        }
    }

    private final class ValueSlider extends AbstractSliderButton {
        final String label, unit;
        String display;
        final DoubleConsumer setter;
        final double min, max;

        ValueSlider(int x, int y, int w, String label, double current, DoubleConsumer setter,
                    double min, double max, String unit) {
            super(x, y, w, 28, Component.empty(), (current - min) / (max - min));
            this.label = label; this.setter = setter; this.min = min; this.max = max; this.unit = unit;
            updateMessage();
        }

        double actual() { return min + value * (max - min); }
        @Override protected void updateMessage() {
            display = "°".equals(unit) ? Math.round(actual())+"°" : "°/s".equals(unit) ? Math.round(actual())+" °/s" : "%".equals(unit) ? Math.round(actual() * 100) + "%"
                    : String.format(java.util.Locale.ROOT, "%.2f%s", actual(), unit);
            setMessage(Component.literal(label + "  /  " + display));
        }
        @Override protected void applyValue() { setter.accept(actual()); save(); }
        @Override public boolean isMouseOver(double x, double y) {
            return y >= by - 3 && y < bottom && super.isMouseOver(x, y);
        }
        @Override public void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
            if (getY() >= bottom || getY() + getHeight() <= by - 3) { return; }
            context.enableScissor(bx, by - 3, bx + bw + 1, bottom);
            int left = getX(), right = left + getWidth();
            if (isFocused() || isMouseOver(mouseX, mouseY)) surface(context, left, getY(), getWidth(), getHeight(), TILE);
            int valueX = right - 5 - font.width(display);
            context.drawString(font, fit(font, label, valueX - left - 10), left + 4, getY() + 4, TEXT, false);
            context.drawString(font, display, valueX, getY() + 4, CYAN, false);
            int start = left + 4, end = right - 4, y = getY() + 21;
            int at = start + (int) ((end - start) * value);
            context.fill(start, y, end, y + 2, 0xFF394C60);
            context.fill(start, y, at, y + 2, CYAN);
            context.fill(at - 2, y - 2, at + 2, y + 4, 0xFFD4FFFF);
            context.disableScissor();
        }
    }
}

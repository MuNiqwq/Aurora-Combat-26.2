package dev.codex.middleclickpearl;

import com.google.gson.*;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.ZipFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.resources.soundss.AudioStream;
import net.minecraft.client.resources.soundss.JOrbisAudioStream;
import net.minecraft.client.resources.soundss.SoundManager;
import net.minecraft.client.resources.soundss.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class BladeAudio {
    private record Sample(Identifier id,float volume) {}
    private record Cue(float time,List<Sample> sounds) {}
    private record FileRef(Path pack,String entry) {}
    private static final Map<Identifier,FileRef> files=new ConcurrentHashMap<>();
    private static final List<SoundInstance> voices=new ArrayList<>();
    private final Map<String,List<Cue>> events=new HashMap<>();
    private List<Cue> playing=List.of();
    private int cursor;

    void add(String clip,float time,Path pack,String folder,JsonArray choices) {
        List<Sample> samples=new ArrayList<>();
        for(var value:choices) {
            var v=value.getAsJsonObject();
            String file=v.get("name").getAsString().split(":")[1];
            var id=Identifier.fromNamespaceAndPath("aurora_blade",file);
            files.put(Identifier.fromNamespaceAndPath("aurora_blade","sounds/"+file+".ogg"),new FileRef(pack,folder+file+".ogg"));
            samples.add(new Sample(id,v.has("volume")?v.get("volume").getAsFloat():1));
        }
        var list=events.computeIfAbsent(clip,k->new ArrayList<>());
        list.add(new Cue(time,samples));
        list.sort(Comparator.comparingDouble(Cue::time));
    }

    static void stop() {
        for(var sound:voices)Minecraft.getInstance().getSoundManager().stop(sound);
        voices.clear();
    }

    void start(String action) {
        stop();
        cursor=0;
        playing=events.getOrDefault(action,List.of());
    }

    void tick(float time) {
        while(cursor<playing.size() && playing.get(cursor).time<=time) {
            var choices=playing.get(cursor++).sounds;
            var sample=choices.get(ThreadLocalRandom.current().nextInt(choices.size()));
            float gain=(float)AuroraClient.config.bladeVolume*sample.volume;
            if(gain<=0)continue;
            var sound=new Voice(sample.id,gain);
            Minecraft.getInstance().getSoundManager().play(sound);
            voices.add(sound);
        }
    }

    private static final class Voice extends AbstractSoundInstance {
        Voice(Identifier key,float gain) {
            super(key,SoundSource.PLAYERS,RandomSource.create());
            sound=new Sound(key,r->1,r->1,1,Sound.Type.FILE,true,false,16);
            volume=gain;
            relative=true;
            attenuation=SoundInstance.Attenuation.NONE;
        }
        @Override public WeighedSoundEvents resolve(SoundManager manager) {return new WeighedSoundEvents(identifier,null);}
    }

    public static CompletableFuture<AudioStream> open(Identifier id) {
        var ref=files.get(id);
        return CompletableFuture.supplyAsync(()->{
            try(var zip=new ZipFile(ref.pack.toFile());var in=zip.getInputStream(zip.getEntry(ref.entry))) {
                return new JOrbisAudioStream(new ByteArrayInputStream(in.readAllBytes()));
            } catch(IOException e) { throw new CompletionException(e); }
        });
    }
}

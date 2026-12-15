package com.hbm.port.block.machines7;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;

enum Track {
    HATCH("Hatch Siren", "alarm.hatch", "LOOP", 3358839, 250),
    ATUOPILOT("Autopilot Disconnected", "alarm.autopilot", "LOOP", 11908533, 50),
    AMS_SIREN("AMS Siren", "alarm.amsSiren", "LOOP", 15055698, 50),
    BLAST_DOOR("Blast Door Alarm", "alarm.blastDoorAlarm", "LOOP", 11665408, 50),
    APC_LOOP("APC Siren", "alarm.apcLoop", "LOOP", 3565216, 50),
    KLAXON("Klaxon", "alarm.klaxon", "LOOP", 8421504, 50),
    KLAXON_A("Vault Door Alarm", "alarm.foKlaxonA", "LOOP", 0x8c810b, 50),
    KLAXON_B("Security Alert", "alarm.foKlaxonB", "LOOP", 0x76818e, 50),
    SIREN("Standard Siren", "alarm.regularSiren", "LOOP", 6684672, 100),
    CLASSIC("Classic Siren", "alarm.classic", "LOOP", 0xc0cfe8, 100),
    BANK_ALARM("Bank Alarm", "alarm.bankAlarm", "LOOP", 3572962, 100),
    BEEP_SIREN("Beep Siren", "alarm.beepSiren", "LOOP", 13882323, 100),
    CONTAINER_ALARM("Container Alarm", "alarm.containerAlarm", "LOOP", 14727839, 100),
    SWEEP_SIREN("Sweep Siren", "alarm.sweepSiren", "LOOP", 15592026, 500),
    STRIDER_SIREN("Missile Silo Siren", "alarm.striderSiren", "LOOP", 11250586, 500),
    AIR_RAID("Air Raid Siren", "alarm.airRaid", "LOOP", 0xDF3795, 500),
    NOSTROMO_SIREN("Nostromo Self Destruct", "alarm.nostromoSiren", "LOOP", 0x5dd800, 100),
    EAS_ALARM("EAS Alarm Screech", "alarm.easAlarm", "LOOP", 0xb3a8c1, 50),
    APC_PASS("APC Pass", "alarm.apcPass", "PASS", 3422163, 50),
    RAZORTRAIN("Razortrain Horn", "alarm.razortrainHorn", "SOUND", 7819501, 250);

    final String title, key, type;
    final int color, volume;
    RegistryObject<Item> item;

    Track(String title, String key, String type, int color, int volume) {
        this.title = title;
        this.key = key;
        this.type = type;
        this.color = color;
        this.volume = volume;
    }

    static final class Cassette extends Item {
        final Track track;
        Cassette(Track track) { super(new Properties().stacksTo(1)); this.track = track; }
        @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Siren sound cassette:"));
            lines.add(Component.literal("   Name: " + track.title));
            lines.add(Component.literal("   Type: " + track.type));
            lines.add(Component.literal("   Volume: " + track.volume));
        }
    }
}

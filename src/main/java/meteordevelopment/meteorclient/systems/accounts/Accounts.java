/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.accounts;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.System;
import meteordevelopment.meteorclient.systems.Systems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Accounts extends System<Accounts> implements Iterable<Account<?>> {
    private final List<Account<?>> accounts = new ArrayList<>();

    public Accounts() {
        // No file is registered: account credentials live only for this process.
        super(null);
    }

    public static Accounts get() {
        return Systems.get(Accounts.class);
    }

    public void add(Account<?> account) {
        accounts.add(account);
        save();
    }

    public boolean exists(Account<?> account) {
        return accounts.contains(account);
    }

    public void remove(Account<?> account) {
        if (accounts.remove(account)) {
            save();
        }
    }

    public int size() {
        return accounts.size();
    }

    @Override
    public @NonNull Iterator<Account<?>> iterator() {
        return accounts.iterator();
    }

    @Override
    public void load(File folder) {
        // Remove the previous version's exact cache, without making a credential backup.
        // Do not clear live accounts when the user reloads other settings.
        File legacy = new File(folder == null ? MeteorClient.FOLDER : folder, "accounts.nbt");
        try {
            Files.deleteIfExists(legacy.toPath());
        } catch (IOException e) {
            MeteorClient.LOG.warn("Could not remove legacy account cache: {}", legacy, e);
        }
    }

    @Override
    public CompoundTag toTag() {
        // Clipboard exports must not become another way to persist credentials.
        CompoundTag tag = new CompoundTag();
        tag.put("accounts", new ListTag());
        return tag;
    }

    @Override
    public Accounts fromTag(CompoundTag tag) {
        // Do not restore credential-bearing accounts from old caches or clipboard data.
        return this;
    }
}

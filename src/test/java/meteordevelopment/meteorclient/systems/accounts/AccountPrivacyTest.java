package meteordevelopment.meteorclient.systems.accounts;

import meteordevelopment.meteorclient.systems.accounts.types.MicrosoftAccount;
import meteordevelopment.meteorclient.systems.accounts.types.SessionAccount;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/** Regression tests exercising the actual account serializers with synthetic credentials. */
public final class AccountPrivacyTest {
    public static void main(String[] args) throws Exception {
        String secret = "synthetic-sensitive-token-never-write-this";
        MicrosoftAccount microsoft = new MicrosoftAccount(secret);
        SessionAccount session = new SessionAccount(secret);
        check(!microsoft.toTag().toString().contains(secret), "Microsoft refresh token serialized");
        check(!session.toTag().toString().contains(secret), "Session token serialized");
        check(!session.toTag().contains("name") && !session.toTag().contains("token"), "Session credential fields serialized");

        // Exercise all base-account variants, including third-party account credentials.
        for (AccountType type : AccountType.values()) {
            if (type == AccountType.Cracked) continue;
            check(!new TestAccount(type, secret).toTag().toString().contains(secret), "Credential serialized for " + type);
        }

        Accounts accounts = new Accounts();
        accounts.add(microsoft);
        accounts.add(session);
        accounts.save(); // Must not need a game instance or create any backing file.
        check(accounts.getFile() == null, "Accounts still have a backing file");
        check(accounts.size() == 2, "Session accounts must remain usable in memory");
        check(accounts.toTag().getListOrEmpty("accounts").isEmpty(), "Bulk export contains accounts");
        check(!accounts.toTag().toString().contains(secret), "Bulk export leaks a token");

        CompoundTag legacy = new CompoundTag();
        ListTag oldAccounts = new ListTag();
        CompoundTag oldAccount = new CompoundTag();
        oldAccount.putString("type", "Microsoft");
        oldAccount.putString("name", secret);
        oldAccounts.add(oldAccount);
        legacy.put("accounts", oldAccounts);
        Accounts restored = new Accounts();
        restored.fromTag(legacy);
        check(restored.size() == 0, "Legacy credentials were restored");
        accounts.fromTag(legacy);
        check(accounts.size() == 2, "Settings reload must not erase live accounts");
        java.nio.file.Path folder = java.nio.file.Files.createTempDirectory("meteor-account-privacy-test-");
        try {
            java.nio.file.Path cache = folder.resolve("accounts.nbt");
            java.nio.file.Path unrelated = folder.resolve("other-settings.txt");
            java.nio.file.Files.writeString(cache, secret);
            java.nio.file.Files.writeString(unrelated, "keep");
            accounts.load(folder.toFile());
            check(!java.nio.file.Files.exists(cache), "Legacy credential cache was not removed");
            check(java.nio.file.Files.readString(unrelated).equals("keep"), "Unrelated settings were modified");
            accounts.load(folder.toFile()); // A second load must be harmless.
            check(accounts.size() == 2, "Cache cleanup cleared live accounts");
        } finally {
            try (var files = java.nio.file.Files.list(folder)) {
                for (var file : files.toList()) java.nio.file.Files.deleteIfExists(file);
            }
            java.nio.file.Files.deleteIfExists(folder);
        }
        System.out.println("Account privacy: serialization, memory-only storage, and legacy-import checks passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class TestAccount extends Account<TestAccount> {
        private TestAccount(AccountType type, String secret) { super(type, secret); }
        @Override public boolean fetchInfo() { return false; }
    }
}

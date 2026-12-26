package net.justonedev.mc.backpacks.main.resourcepack;

import java.util.UUID;

public class Resourcepack {
	
	// Generated using [Windows: certutil -hashfile "§eBackpacks - 26.4.zip" SHA1  MacOS: shasum -a 1 "Pack.zip"]
	
	private final String RESOURCE_PACK_URL;
	private final UUID RESOURCE_PACK_UUID;
	private final byte[] RESOURCE_PACK_SHA1;
    private final boolean isForce;
	
	public Resourcepack(String packURL, String packSHA1) {
        this(packURL, packSHA1, false);
    }

	public Resourcepack(String packURL, String packSHA1, boolean force) {
		RESOURCE_PACK_URL = packURL;
		RESOURCE_PACK_UUID = generateUUID(packSHA1);
		RESOURCE_PACK_SHA1 = hexStringToByteArray(packSHA1);
        this.isForce = force;
	}

    private static UUID generateUUID(String packSHA1) {
        return UUID.nameUUIDFromBytes(packSHA1.getBytes());
    }
	
	// Helper method to convert SHA-1 hash string to byte array
	private static byte[] hexStringToByteArray(String s) {
		int len = s.length();
		byte[] data = new byte[len / 2];
		for (int i = 0; i < len; i += 2) {
			data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
					+ Character.digit(s.charAt(i+1), 16));
		}
		return data;
	}

    public String getRESOURCE_PACK_URL() {
        return RESOURCE_PACK_URL;
    }

    public UUID getRESOURCE_PACK_UUID() {
        return RESOURCE_PACK_UUID;
    }

    public byte[] getRESOURCE_PACK_SHA1() {
        return RESOURCE_PACK_SHA1;
    }

    public boolean isForce() {
        return isForce;
    }
}

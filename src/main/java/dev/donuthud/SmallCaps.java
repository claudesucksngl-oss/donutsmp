package dev.donuthud;

/** Turns "saoqa" into "ꜱᴀᴏǫᴀ" like the DonutSMP sidebar title. */
public final class SmallCaps {
	private static final String FROM = "abcdefghijklmnopqrstuvwxyz";
	private static final String TO = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";

	private SmallCaps() { }

	public static String convert(String s) {
		StringBuilder out = new StringBuilder(s.length());
		for (char ch : s.toCharArray()) {
			int i = FROM.indexOf(Character.toLowerCase(ch));
			out.append(i >= 0 ? TO.charAt(i) : ch);
		}
		return out.toString();
	}
}

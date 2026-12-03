package com.createengines.engine.blueprint;

import java.util.Locale;

/** Names derived from a blueprint's own, in plain Java so the rules are tested without a game. */
public final class BlueprintNames {

	private BlueprintNames() {
	}

	/**
	 * A name or builder as it may be shown: without the characters that change how text is drawn or read. Minecraft draws a
	 * section sign followed by a letter as a colour or style (so a pasted name could pass itself off as a game message), and
	 * invisible and direction-changing characters (zero width, bidirectional marks, line and paragraph separators) can
	 * make one name look like another or push text out of place. Unpaired surrogates are not text at all. Everything else,
	 * including letters of any script and emoji, is kept. Control characters are not touched here: {@link BlueprintRules}
	 * refuses those.
	 */
	public static String clean(String text) {
		if (text == null || text.isEmpty())
			return "";
		StringBuilder out = null;
		for (int i = 0; i < text.length();) {
			int point = text.codePointAt(i);
			int width = Character.charCount(point);
			if (disguises(point)) {
				if (out == null)
					out = new StringBuilder(text.length()).append(text, 0, i);
			} else if (out != null)
				out.appendCodePoint(point);
			i += width;
		}
		return out == null ? text : out.toString();
	}

	private static boolean disguises(int point) {
		if (point == '§')
			return true;
		int type = Character.getType(point);
		return type == Character.FORMAT || type == Character.LINE_SEPARATOR || type == Character.PARAGRAPH_SEPARATOR
			|| type == Character.SURROGATE;
	}

	/**
	 * Whether a player's name can be used as the name of a folder: letters, digits, underscore, dash and dot, not starting with
	 * a dot (so never {@code .} or {@code ..}), and short. A name a server lets in on its own authority may hold a slash.
	 */
	public static boolean isSafeFolder(String name) {
		if (name == null || name.isEmpty() || name.length() > 32 || name.charAt(0) == '.')
			return false;
		for (int i = 0; i < name.length(); i++) {
			char c = name.charAt(i);
			if (!(c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_' || c == '-' || c == '.'))
				return false;
		}
		return true;
	}

	/**
	 * A file name stem for a blueprint: lower case letters and digits, runs of anything else closed up to one underscore,
	 * no underscore at either end, and {@code engine} if nothing is left. It can hold no path character, so a blueprint's
	 * name can never place a file anywhere but where it is meant to go.
	 */
	public static String fileName(String name) {
		StringBuilder clean = new StringBuilder();
		for (char c : name.toLowerCase(Locale.ROOT)
			.toCharArray())
			if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9')
				clean.append(c);
			else if (clean.length() > 0 && clean.charAt(clean.length() - 1) != '_')
				clean.append('_');
		int end = clean.length();
		while (end > 0 && clean.charAt(end - 1) == '_')
			end--;
		return end == 0 ? "engine" : clean.substring(0, end);
	}
}

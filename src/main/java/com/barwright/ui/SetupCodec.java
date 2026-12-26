package com.barwright.ui;

import com.barwright.BarwrightConfig;
import com.barwright.theme.Theme;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.stream.JsonReader;
import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.config.ConfigItemDescriptor;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.FontType;
import net.runelite.client.config.Range;

/** Turns all settings into one line of text and back. */
@Singleton
class SetupCodec
{
	/** Changes when old setups can no longer be read. */
	static final String PREFIX = "betterstatusbars1:";

	private static final int MAX_TEXT = 20_000;
	private static final int MAX_JSON = 60_000;
	private static final int MAX_FONT_SIZE = 200;

	/** The message is shown to the user. */
	static class InvalidSetupException extends Exception
	{
		InvalidSetupException(String message)
		{
			super(message);
		}
	}

	private final Gson gson;
	private final ConfigManager configManager;
	private final BarwrightConfig config;
	private final AppearanceStore store;

	@Inject
	SetupCodec(Gson gson, ConfigManager configManager, BarwrightConfig config, AppearanceStore store)
	{
		this.gson = gson;
		this.configManager = configManager;
		this.config = config;
		this.store = store;
	}

	String copy()
	{
		Map<String, String> values = new TreeMap<>();
		for (ConfigItemDescriptor item : configManager.getConfigDescriptor(config).getItems())
		{
			String value = configManager.getConfiguration(BarwrightConfig.GROUP, item.key());
			if (value != null)
			{
				values.put(item.key(), value);
			}
		}
		return encode(gson.toJson(values));
	}

	/** Changes nothing unless the whole text is valid. Settings it leaves out go back to default. */
	void paste(String text) throws InvalidSetupException
	{
		Map<String, String> values = parse(text);
		Map<String, ConfigItemDescriptor> items = new HashMap<>();
		for (ConfigItemDescriptor item : configManager.getConfigDescriptor(config).getItems())
		{
			items.put(item.key(), item);
		}
		for (Map.Entry<String, String> e : values.entrySet())
		{
			ConfigItemDescriptor item = items.get(e.getKey());
			if (item == null)
			{
				throw new InvalidSetupException("This setup has a setting this version does not know. It may come from a newer version.");
			}
			if (!isValid(item, e.getValue()))
			{
				throw new InvalidSetupException("This setup has a bad value for \"" + item.name() + "\".");
			}
		}

		// The main theme cannot follow itself; it looks like the default then, so store that
		values.remove("theme", Theme.SAME_AS_MAIN.name());

		store.batch(() ->
		{
			for (String key : items.keySet())
			{
				String value = values.get(key);
				if (value == null)
				{
					configManager.unsetConfiguration(BarwrightConfig.GROUP, key);
				}
				else
				{
					configManager.setConfiguration(BarwrightConfig.GROUP, key, value);
				}
			}
			configManager.setDefaultConfiguration(config, false);
		});
	}

	void resetAll()
	{
		store.batch(() -> configManager.setDefaultConfiguration(config, true));
	}

	private Map<String, String> parse(String text) throws InvalidSetupException
	{
		String trimmed = text == null ? "" : text.trim();
		if (!trimmed.startsWith(PREFIX))
		{
			throw new InvalidSetupException("The clipboard does not hold a Better Status Bars setup.");
		}
		if (trimmed.length() > MAX_TEXT)
		{
			throw new InvalidSetupException("This setup is too long to be real.");
		}
		Map<String, String> values = new HashMap<>();
		try (JsonReader json = gson.newJsonReader(new StringReader(decode(trimmed))))
		{
			// Read piece by piece: a setup is flat, so anything nested stops here however deep it goes
			json.beginObject();
			while (json.hasNext())
			{
				values.put(json.nextName(), json.nextString());
			}
			json.endObject();
		}
		catch (IllegalStateException | IllegalArgumentException | IOException ignored)
		{
			// Reported below
			values.clear();
		}
		if (values.isEmpty())
		{
			throw new InvalidSetupException("This setup is damaged or incomplete. Copy it again.");
		}
		return values;
	}

	static String encode(String json)
	{
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DeflaterOutputStream out = new DeflaterOutputStream(bytes))
		{
			out.write(json.getBytes(StandardCharsets.UTF_8));
		}
		catch (IOException e)
		{
			throw new IllegalStateException(e);
		}
		return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
	}

	private static String decode(String text) throws IOException
	{
		byte[] bytes = Base64.getUrlDecoder().decode(text.substring(PREFIX.length()));
		try (InflaterInputStream in = new InflaterInputStream(new ByteArrayInputStream(bytes)))
		{
			byte[] json = in.readNBytes(MAX_JSON + 1);
			if (json.length > MAX_JSON)
			{
				throw new IOException("too long");
			}
			return new String(json, StandardCharsets.UTF_8);
		}
	}

	private boolean isValid(ConfigItemDescriptor item, String value)
	{
		Class<?> type = item.getType() instanceof Class ? (Class<?>) item.getType() : Object.class;
		if (type == boolean.class)
		{
			return value.equals("true") || value.equals("false");
		}
		if (type == FontType.class)
		{
			return isValidFont(value);
		}
		if (type.isEnum())
		{
			for (Object constant : type.getEnumConstants())
			{
				if (((Enum<?>) constant).name().equals(value))
				{
					return true;
				}
			}
			return false;
		}
		if (type != int.class && type != Color.class)
		{
			return false;
		}
		try
		{
			int number = Integer.parseInt(value);
			Range range = item.getRange();
			return type == Color.class || range == null || number >= range.min() && number <= range.max();
		}
		catch (NumberFormatException e)
		{
			return false;
		}
	}

	private boolean isValidFont(String value)
	{
		try
		{
			FontType font = gson.fromJson(value, FontType.class);
			return font != null && font.getFamily() != null && !font.getFamily().isEmpty()
				&& font.getSize() > 0 && font.getSize() <= MAX_FONT_SIZE;
		}
		catch (JsonParseException e)
		{
			return false;
		}
	}
}

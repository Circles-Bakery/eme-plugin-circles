package org.circlesbakery.inventory;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Date;
import java.util.UUID;
import org.entermediadb.ai.skills.AgentWorkspace;
import org.entermediadb.asset.MediaArchive;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.openedit.Data;
import org.openedit.OpenEditException;
import org.openedit.data.Searcher;
import org.openedit.users.User;
import org.openedit.users.UserManager;
import org.openedit.util.JSONParser;

/**
 * Replaces finder's AgentWorkspace bean. A WhatsApp sender works in their own folder, with the skills of the
 * profile they write to and their own login to this server's MCP tools.
 */
public class SenderWorkspace extends AgentWorkspace
{
	/** The MCP server's name in opencode.json; only a WhatsApp sender's folder has it */
	protected static final String MCP_SERVER = "eme";

	/** Creates or updates a sender's folder; the skills come from /site/[inProfileId] */
	public void prepareSender(MediaArchive inArchive, String inUserId, String inProfileId)
	{
		if (sourceSkills(inArchive, inProfileId) == null)
		{
			return; // no skills for this profile, so finder answers that none was created yet
		}
		File folder = folderFor(inArchive, inUserId);
		syncSkills(inArchive, inProfileId, folder);
		syncInstructions(inArchive, inProfileId, folder);
		connectMcp(inArchive, inUserId);
	}

	/** A sender may not read the logins in their folder */
	@Override
	@SuppressWarnings("unchecked")
	public JSONArray permissions(MediaArchive inArchive, String inUserId)
	{
		JSONArray rules = super.permissions(inArchive, inUserId);
		if (isSender(inUserId))
		{
			for (String secret : new String[] {"*opencode.json", "*.env"})
			{
				rules.add(rule("read", secret, "deny"));
			}
			rules.add(rule("grep", "*", "deny"));
		}
		return rules;
	}

	protected boolean isSender(String inUserId)
	{
		JSONObject mcp = (JSONObject) readConfig(inUserId).get("mcp");
		JSONObject servers = mcp == null ? null : (JSONObject) mcp.get("servers");
		return servers != null && servers.containsKey(MCP_SERVER);
	}

	protected JSONObject readConfig(String inUserId)
	{
		File config = new File(userFolder(inUserId), "opencode.json");
		if (!config.isFile())
		{
			return new JSONObject();
		}
		try
		{
			return (JSONObject) new JSONParser().parse(new String(Files.readAllBytes(config.toPath()), StandardCharsets.UTF_8));
		}
		catch (Exception e)
		{
			throw new OpenEditException("Could not read " + config.getAbsolutePath(), e);
		}
	}

	/**
	 * Logs the sessions in a user's folder in to this server's MCP tools as that user, by writing an
	 * application password into their opencode.json. Does nothing while the one there still works.
	 */
	@SuppressWarnings("unchecked")
	protected void connectMcp(MediaArchive inArchive, String inUserId)
	{
		File config = new File(userFolder(inUserId), "opencode.json");
		UserManager users = inArchive.getUserManager();
		try
		{
			JSONObject json = readConfig(inUserId);
			JSONObject mcp = child(json, "mcp");
			JSONObject server = child(child(mcp, "servers"), MCP_SERVER);
			JSONObject headers = child(server, "headers");
			String authorization = (String) headers.get("Authorization");
			User current = authorization == null ? null : users.getUserByBearerToken(authorization.substring("Bearer ".length()));
			if (current != null && inUserId.equals(current.getId()))
			{
				return;
			}

			String secret = users.getStringEncryption().generateAppSecret();
			Searcher keys = inArchive.getSearcherManager().getSearcher("system", "userkey");
			Data key = keys.createNewData();
			key.setId(UUID.randomUUID().toString().replace("-", ""));
			key.setValue("userid", inUserId);
			key.setValue("label", "Chat session tools");
			key.setValue("created", new Date());
			key.setValue("enabled", true);
			key.setValue("keytype", "apppassword");
			key.setValue("algorithm", "SHA-256");
			key.setValue("secrethash", users.getStringEncryption().getSha256(secret));
			keys.saveData(key);

			headers.put("Authorization", "Bearer " + users.getStringEncryption().createAppPassword(key.getId(), secret));
			server.put("type", "remote");
			server.put("url", "http://localhost:8080/" + inArchive.getMediaDbId() + "/ai/mcp/");
			server.put("oauth", false);
			child(server, "timeout").put("execution", 120000); // counting a photo takes a while
			server.put("codemode", false); // plain tools; small models do badly at writing code to call them
			mcp.remove("eme-mediadb"); // from the template, in a form OpenCode v2 does not read
			Files.write(config.toPath(), json.toJSONString().getBytes(StandardCharsets.UTF_8));
			Files.setPosixFilePermissions(config.toPath(), PosixFilePermissions.fromString("rw-------"));
		}
		catch (Exception e)
		{
			throw new OpenEditException("Could not set up the tools in " + config.getAbsolutePath(), e);
		}
	}

	@SuppressWarnings("unchecked")
	protected JSONObject child(JSONObject inParent, String inKey)
	{
		JSONObject child = (JSONObject) inParent.get(inKey);
		if (child == null)
		{
			child = new JSONObject();
			inParent.put(inKey, child);
		}
		return child;
	}
}

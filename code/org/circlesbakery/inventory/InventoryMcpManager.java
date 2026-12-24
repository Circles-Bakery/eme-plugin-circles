package org.circlesbakery.inventory;

import java.util.Map;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.entermediadb.jsonrpc.JsonRpcResponseBuilder;
import org.entermediadb.mcp.server.McpManager;
import org.json.simple.JSONObject;
import org.openedit.WebPageRequest;

/**
 * Replaces finder's mcpManager bean to add the inventory tools. They are described in the mediadb plugin's
 * ai/mcp/method/tools/list.json, which lists them when $inventorytools is true.
 */
public class InventoryMcpManager extends McpManager
{
	private static final Log log = LogFactory.getLog(InventoryMcpManager.class);

	public InventoryToolManager getInventoryToolManager()
	{
		return (InventoryToolManager) getModuleManager().getBean(getCatalogId(), "inventoryToolManager");
	}

	@Override
	public String buildResponse(WebPageRequest inReq, String cmd, JSONObject payload) throws Exception
	{
		if ("tools/list".equals(cmd))
		{
			inReq.putPageValue("inventorytools", getInventoryToolManager().canUse(inReq.getUser()));
		}
		else if ("tools/call".equals(cmd))
		{
			JSONObject params = (JSONObject) payload.get("params");
			String name = params == null ? null : (String) params.get("name");
			if (name != null && name.startsWith(InventoryToolManager.TOOL_PREFIX))
			{
				// Answered right away, there is no job to poll
				JsonRpcResponseBuilder response = new JsonRpcResponseBuilder(payload.get("id"));
				try
				{
					return response.withResponse(getInventoryToolManager().call(inReq.getUser(), name, (Map) params.get("arguments")), false).build();
				}
				catch (Exception ex)
				{
					log.error("MCP tool failed: " + name, ex);
					return response.withResponse(ex.getMessage(), true).build();
				}
			}
		}
		return super.buildResponse(inReq, cmd, payload);
	}
}

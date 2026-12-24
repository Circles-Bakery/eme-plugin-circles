package org.circlesbakery.inventory;

import org.entermediadb.ai.ChatMessageContext;
import org.entermediadb.ai.skills.VisitorChatSkill;
import org.entermediadb.ai.skills.VisitorMessage;
import org.entermediadb.mcp.client.OpenCodeClient;
import org.json.simple.JSONArray;
import org.openedit.Data;
import org.openedit.MultiValued;

/**
 * Replaces finder's employeeChatSkill bean. WhatsApp senders get their own workspace, and photos are read by
 * the vision server through a tool instead of being sent to the chat model.
 */
public class InventoryChatSkill extends VisitorChatSkill
{
	@Override
	protected void streamTurn(ChatMessageContext inContext, MultiValued inAgentMessage, String inPrompt, VisitorMessage inTurn) throws InterruptedException
	{
		String prompt = isWhatsAppChat(inContext.getChannel()) ? withPhotoNote(inContext.getUserMessage(), inPrompt) : inPrompt;
		super.streamTurn(inContext, inAgentMessage, prompt, inTurn);
	}

	protected String withPhotoNote(Data inMessage, String inPrompt)
	{
		Data attachment = getMediaArchive().query("chatterboxattachment").exact("messageid", inMessage.getId()).searchOne();
		if (attachment == null)
		{
			return inPrompt;
		}
		return inPrompt + "\n\n[A photo is attached to this message. You cannot see it yourself; use a photo tool if you have one.]";
	}

	/** The chat model only takes text */
	@Override
	protected JSONArray imagesOf(Data inMessage)
	{
		return null;
	}

	@Override
	protected String findOrCreateSession(OpenCodeClient inClient, ChatMessageContext inContext, String inPrompt)
	{
		Data channel = inContext.getChannel();
		if (isWhatsAppChat(channel))
		{
			SenderWorkspace workspace = (SenderWorkspace) getMediaArchive().getBean("AgentWorkspace");
			workspace.prepareSender(getMediaArchive(), workspace.workspaceUserOf(channel), channel.get("dataid"));
		}
		return super.findOrCreateSession(inClient, inContext, inPrompt);
	}
}

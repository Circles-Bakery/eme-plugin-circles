# eme-plugin-circles

Circles Bakery's server code for eMedia. Install it by adding `plugins/circles.json` and running `bin/plugins.sh update`.

- `InventoryToolManager`: the `inventory_*` MCP tools. They count stock in a photo with the vision server and update `cbinventoryitem` and `cbinventorymove`. Only people in `cbrole` and administrators may use them.
- `InventoryMcpManager`, `InventoryChatSkill`, `SenderWorkspace`: subclasses that replace the `mcpManager`, `employeeChatSkill` and `AgentWorkspace` beans of `finder`.

The assistant's instructions and skills are in the private `circles-skills` repo.

It needs the Circles-Bakery forks of `eme-plugin-mediadb` (tool descriptions, vision prompt) and `eme-plugin-catalog` (the `cb*` tables).

package com.createcrystalindustry.network;

import com.createcrystalindustry.menu.FactoryGaugeProductsMenu;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * 工厂仪表 C2S 配置包共用的服务端校验。
 */
final class GaugePayloadGuards {

    /** 配置距离上限：比原版方块交互距离宽裕，同时拦住远程改面板。 */
    static final double MAX_INTERACT_DISTANCE = 8.0;

    private GaugePayloadGuards() {
    }

    /** 面板必须仍在本玩家当前的维度、区块已加载、且位于可交互距离内。 */
    static boolean canReach(ServerPlayer player, FactoryPanelBehaviour behaviour) {
        if (player == null || behaviour == null || player.isSpectator() || behaviour.blockEntity == null)
            return false;
        Level level = behaviour.blockEntity.getLevel();
        if (level == null || level != player.level())
            return false;
        return player.canInteractWithBlock(behaviour.getPos(), MAX_INTERACT_DISTANCE);
    }

    /**
     * 第二界面专属的操作只接受「当前打开的产物菜单正属于这个仪表」的情况。
     */
    static FactoryGaugeProductsMenu openProductMenu(ServerPlayer player, FactoryPanelPosition position) {
        if (player == null || position == null)
            return null;
        if (!(player.containerMenu instanceof FactoryGaugeProductsMenu menu))
            return null;
        FactoryPanelBehaviour behaviour = menu.contentHolder;
        if (behaviour == null || !position.equals(behaviour.getPanelPosition()))
            return null;
        return canReach(player, behaviour) ? menu : null;
    }
}

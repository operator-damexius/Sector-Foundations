package data.scripts.shipsystems;

import org.lwjgl.util.vector.Vector2f;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipCommand;
import com.fs.starfarer.api.combat.ShipSystemAIScript;
import com.fs.starfarer.api.combat.ShipSystemAPI;
import com.fs.starfarer.api.combat.ShipwideAIFlags;

public class ResonanceCascadeAI implements ShipSystemAIScript {
    private ShipAPI ship;
    private ShipSystemAPI system;
    private CombatEngineAPI engine;

    @Override
    public void init(ShipAPI ship, ShipSystemAPI system, ShipwideAIFlags flags, CombatEngineAPI engine) {
        this.ship = ship;
        this.system = system;
        this.engine = engine;
    }

    @Override
    public void advance(float amount, Vector2f missileDangerDir, Vector2f collisionDangerDir, ShipAPI target) {
        if (engine.isPaused() || !ship.isAlive()
                || (ship == engine.getPlayerShip() && !engine.isUIAutopilotOn())
                || system.isActive() || system.isCoolingDown() || system.isOutOfAmmo()
                || !system.canBeActivated() || ship.getFluxTracker().isOverloadedOrVenting()) return;

        for (ShipAPI enemy : engine.getShips()) {
            if (ResonanceCascadeStats.isEligibleTarget(ship, enemy)) {
                ship.giveCommand(ShipCommand.USE_SYSTEM, null, 0);
                return;
            }
        }
    }
}

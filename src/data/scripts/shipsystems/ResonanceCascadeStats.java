package data.scripts.shipsystems;

import java.awt.Color;
import java.util.List;
import org.lwjgl.util.vector.Vector2f;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.impl.combat.BaseShipSystemScript;
import com.fs.starfarer.api.util.Misc;

// --- GRAPHICSLIB IMPORTS ---
import org.dark.shaders.distortion.DistortionShader;
import org.dark.shaders.distortion.RippleDistortion;
import org.dark.shaders.light.LightShader;
import org.dark.shaders.light.StandardLight;

public class ResonanceCascadeStats extends BaseShipSystemScript {

    // --- CONFIGURATION ---
    public static final float RANGE = 3000f;        
    public static final float EMP_DAMAGE = 40000f; 
    public static final float HULL_DAMAGE = 600f;  
    
    // Shrouded-inspired crimson glow and dark clouds.
    public static final Color PARTICLE_CORE = new Color(255, 75, 110, 255);
    public static final Color FLASH_COLOR = new Color(150, 0, 30, 255);
    public static final Color CLOUD_COLOR = new Color(100, 0, 25, 180);
    public static final Color CLOUD_SHADOW = new Color(40, 0, 10, 160);
    // Invisible for EMP arcs (we use the glow instead)
    public static final Color INVISIBLE = new Color(0, 0, 0, 0);

    private boolean hasFired = false;

    public static boolean isEligibleTarget(ShipAPI ship, ShipAPI target) {
        return target != ship && target.getOwner() != ship.getOwner()
                && !target.isHulk() && !target.isPhased()
                && Misc.getDistance(ship.getLocation(), target.getLocation()) <= RANGE;
    }

    public void apply(MutableShipStatsAPI stats, String id, State state, float effectLevel) {
        ShipAPI ship = null;
        if (stats.getEntity() instanceof ShipAPI) {
            ship = (ShipAPI) stats.getEntity();
        } else {
            return;
        }

        // 1. CHARGE UP
        if (state == State.IN) {
            hasFired = false; 
            if (Math.random() > 0.5) {
                float r = 1000f * (float)Math.sqrt(Math.random()); 
                float theta = (float)Math.random() * 360f;
                Vector2f spawnLoc = Misc.getUnitVectorAtDegreeAngle(theta);
                spawnLoc.scale(r);
                Vector2f.add(ship.getLocation(), spawnLoc, spawnLoc);

                Vector2f vel = Vector2f.sub(ship.getLocation(), spawnLoc, null);
                vel.scale(2.0f);
                
                Global.getCombatEngine().addHitParticle(spawnLoc, vel, 10f, 0.5f, 0.5f, FLASH_COLOR);
            }
        }

        // 2. DETONATION
        if (state == State.ACTIVE && !hasFired) {
            CombatEngineAPI engine = Global.getCombatEngine();
            Vector2f loc = ship.getLocation();
            Vector2f vel = ship.getVelocity();

            // --- A. GRAPHICSLIB EFFECTS ---
            if (Global.getSettings().getModManager().isModEnabled("shaderLib")) {
                RippleDistortion ripple = new RippleDistortion(loc, vel);
                ripple.setSize(RANGE);              
                ripple.setIntensity(200f);          
                ripple.setFrameRate(60f);           
                ripple.setLifetime(1.0f);           
                ripple.setAutoFadeSizeTime(0.4f);   
                ripple.setAutoFadeIntensityTime(0.8f); 
                DistortionShader.addDistortion(ripple); 

                StandardLight light = new StandardLight(loc, vel, new Vector2f(0,0), null);
                light.setColor(FLASH_COLOR);
                light.setSize(RANGE * 1.5f);        
                light.setIntensity(4.0f);           
                light.setLifetime(0.4f);            
                light.setAutoFadeOutTime(0.8f);     
                LightShader.addLight(light);
            }
            
            // --- B. VANILLA VISUALS ---
            // Large expanding flash
            engine.addSmoothParticle(loc, vel, 2000f, 1.0f, 0.5f, FLASH_COLOR);
            // Smaller, brighter core flash
            engine.addSmoothParticle(loc, vel, 1500f, 1.0f, 0.3f, PARTICLE_CORE);

            // The "Shockwave" Ring of particles
            for (int i = 0; i < 360; i += 1) { 
                float angle = (float) Math.toRadians(i);
                Vector2f pVel = new Vector2f((float)Math.cos(angle) * 5000f, (float)Math.sin(angle) * 5000f);
                Vector2f.add(pVel, vel, pVel);
                engine.addHitParticle(loc, pVel, 30f, 1.0f, 1.5f, PARTICLE_CORE);
            }

            for (int i = 0; i < 48; i++) {
                float angle = (float) Math.toRadians(i * 360f / 48f);
                Vector2f cloudVel = new Vector2f((float) Math.cos(angle) * 5000f,
                        (float) Math.sin(angle) * 5000f);
                Vector2f.add(cloudVel, vel, cloudVel);
                engine.addNegativeNebulaParticle(loc, cloudVel, 360f, 1.5f, 0.1f, 0f, 1.2f, CLOUD_SHADOW);
                engine.addNebulaParticle(loc, cloudVel, 300f, 1.5f, 0.1f, 0f, 1.2f, CLOUD_COLOR);
            }

            Global.getSoundPlayer().playSound("system_emp_emitter_impact", 0.5f, 2.5f, loc, new Vector2f(0,0));

            // --- C. LOGIC ---
            List<ShipAPI> targets = engine.getShips();
            for (ShipAPI target : targets) {
                if (!isEligibleTarget(ship, target)) continue;

                int arcs = 12; 
                for (int i = 0; i < arcs; i++) {
                    engine.spawnEmpArc(
                        ship, loc, target, target,
                        DamageType.ENERGY, 
                        HULL_DAMAGE / arcs, 
                        EMP_DAMAGE / arcs,      
                        100000f,                
                        "tachyon_lance_fire",   
                        35f,                    
                        INVISIBLE, 
                        INVISIBLE  
                    );
                }
                
                if (target.getFluxTracker() != null) {
                    // Ground the target: overloaded (no weapons or shields),
                    // engines dead, and half of its remaining life gone.
                    target.getFluxTracker().forceOverload(4f);
                    target.getEngineController().forceFlameout();
                    target.setHitpoints(Math.max(1f, target.getHitpoints() * 0.5f));
                }

                // Removed Kickback/Push logic here
            }
            hasFired = true; 
        }
    }

    public void unapply(MutableShipStatsAPI stats, String id) {
        hasFired = false;
    }

    public StatusData getStatusData(int index, State state, float effectLevel) {
        if (index == 0 && state == State.IN) return new StatusData("CHARGING NEURAL NOVA", true);
        if (index == 0 && state == State.ACTIVE) return new StatusData("SYSTEM DISCHARGE", true);
        return null;
    }
}
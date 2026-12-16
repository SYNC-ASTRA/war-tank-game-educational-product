package com.syncastra.patterns;

import com.syncastra.core.PatternEventLog;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.builder.TankBuilder;
import com.syncastra.patterns.command.FireCommand;
import com.syncastra.patterns.command.MoveCommand;
import com.syncastra.patterns.command.RotateCommand;
import com.syncastra.patterns.composite.ControlZoneElement;
import com.syncastra.patterns.composite.DestructibleWallElement;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.factory.SkillEffect;
import com.syncastra.patterns.factory.SkillType;
import com.syncastra.patterns.factory.WeightedSkillFactory;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.patterns.state.game.GameStateMachine;
import com.syncastra.patterns.state.game.GameStateType;
import com.syncastra.patterns.state.tank.ArmoredBaseState;
import com.syncastra.patterns.state.tank.DefaultBaseState;
import com.syncastra.patterns.strategy.projectile.GuidedRocket;
import com.syncastra.patterns.strategy.projectile.Projectile;
import com.syncastra.patterns.strategy.projectile.ProximityMine;
import com.syncastra.patterns.strategy.weapon.MineDispenser;
import com.syncastra.patterns.strategy.weapon.RocketCannon;
import com.syncastra.patterns.strategy.weapon.ShotgunCannon;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas educativas que verifican el comportamiento real de cada patrón de diseño implementado.
 */
class DesignPatternsTest {

    private GameMap createEmptyMap(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        var g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return new GameMap(img, new Random(42));
    }

    @Test
    void statePatternControlsTankArmorAndGameLifecycle() {
        GameEventBus bus = new GameEventBus();
        PatternEventLog log = new PatternEventLog();
        bus.subscribe(log);

        // State para el ciclo de vida del juego
        GameStateMachine fsm = new GameStateMachine(bus);
        assertEquals(GameStateType.MENU, fsm.getCurrentType());
        assertFalse(fsm.getCurrentState().canUpdateWorld());

        fsm.transitionTo(GameStateType.PLAYING);
        assertTrue(fsm.getCurrentState().canAcceptGameplayInput());

        fsm.togglePause();
        assertEquals(GameStateType.PAUSED, fsm.getCurrentType());
        assertFalse(fsm.getCurrentState().canUpdateWorld());

        // State para la base del tanque (Armadura vs Normal)
        Tank tank = new TankBuilder().withName("Tester").withEventBus(bus).build();
        assertInstanceOf(DefaultBaseState.class, tank.getBaseState());
        assertEquals(100, tank.getBaseState().getCurrentHealth());

        tank.changeBaseState(new ArmoredBaseState());
        assertEquals(200, tank.getBaseState().getCurrentHealth());
        tank.takeDamage(100);
        // 100 * 0.65 = 65 de daño efectivo -> 135 HP restantes
        assertEquals(135, tank.getBaseState().getCurrentHealth());
        assertFalse(log.getRecentEvents().isEmpty());
    }

    @Test
    void strategyAndFactorySupportShotgunRocketAndNewProximityMines() {
        GameEventBus bus = new GameEventBus();
        WeightedSkillFactory factory = new WeightedSkillFactory(new Random(7));
        GameMap map = createEmptyMap(500, 500);

        Tank shooter = new TankBuilder()
                .withPlayerId(1)
                .atPosition(200, 200)
                .facingAngle(0.0)
                .withEventBus(bus)
                .build();

        Tank target = new TankBuilder()
                .withPlayerId(2)
                .atPosition(180, 200)
                .withEventBus(bus)
                .build();

        // Factory crea la nueva habilidad de Minas y la aplica al tanque
        SkillEffect mineSkill = factory.createSkill(SkillType.MINE);
        assertNotNull(mineSkill.getIcon());
        shooter.applySkill(mineSkill);
        assertInstanceOf(MineDispenser.class, shooter.getWeaponStrategy());

        List<Projectile> dropped = shooter.fire();
        assertEquals(1, dropped.size());
        assertInstanceOf(ProximityMine.class, dropped.get(0));

        Projectile mine = dropped.get(0);
        // Antes de 1 segundo no debe detonar
        mine.update(0.3, map);
        assertFalse(mine.collidesWith(target));

        // Después de armarse (>1.0s) debe detectar al tanque objetivo cercano
        mine.update(0.9, map);
        assertTrue(mine.collidesWith(target));

        // Escopeta dispara 7 perdigones
        shooter.equipWeapon(new ShotgunCannon());
        assertEquals(7, shooter.fire().size());

        // Cohete guiado rota polimórficamente cuando gira el tanque
        shooter.equipWeapon(new RocketCannon());
        List<Projectile> rockets = shooter.fire();
        assertEquals(1, rockets.size());
        assertInstanceOf(GuidedRocket.class, rockets.get(0));
        shooter.rotate(1.0, 0.5);
        assertTrue(shooter.getAngle() > 0.0);
    }

    @Test
    void compositeMapHandlesDestructibleWallsAndControlZone() {
        GameMap map = createEmptyMap(400, 400);
        DestructibleWallElement wall = new DestructibleWallElement(200, 200, 40, 60);
        ControlZoneElement zone = new ControlZoneElement(100, 100, 50);

        map.addDynamicElement(wall);
        map.addDynamicElement(zone);

        assertTrue(map.isWall(200, 200));
        assertFalse(map.isWall(100, 100)); // La zona no bloquea paso
        assertTrue(zone.containsPoint(110, 110));

        // Dañar el bloque hasta destruirlo abre el camino en el Composite
        assertFalse(map.damageDestructibleAt(200, 200, 30));
        assertTrue(map.isWall(200, 200));

        assertTrue(map.damageDestructibleAt(200, 200, 40));
        assertFalse(map.isWall(200, 200));
    }

    @Test
    void commandPatternMovesRotatesAndFiresTank() {
        GameMap map = createEmptyMap(600, 600);
        Tank tank = new TankBuilder().atPosition(200, 200).facingAngle(0.0).build();
        List<Projectile> worldProjectiles = new ArrayList<>();

        new MoveCommand(1.0).execute(tank, 0.5, map, List.of(tank), worldProjectiles);
        assertTrue(tank.getX() > 200.0);

        new RotateCommand(1.0).execute(tank, 0.25, map, List.of(tank), worldProjectiles);
        assertTrue(tank.getAngle() > 0.0);

        new FireCommand().execute(tank, 0.016, map, List.of(tank), worldProjectiles);
        assertEquals(1, worldProjectiles.size());
    }
}

package com.syncastra.core;

import com.syncastra.domain.Tank;
import com.syncastra.domain.TrackMark;
import com.syncastra.patterns.builder.TankBuilder;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.observer.GameEvent;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.patterns.observer.GameEventType;
import com.syncastra.patterns.strategy.ai.GridPathfinder;
import com.syncastra.patterns.strategy.projectile.Projectile;
import com.syncastra.patterns.strategy.projectile.ProximityMine;
import com.syncastra.patterns.strategy.weapon.DefaultCannon;
import com.syncastra.patterns.strategy.weapon.LaserCannon;
import com.syncastra.patterns.strategy.weapon.RocketCannon;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de regresión para colisiones contra muros delgados, túneles de balas,
 * explosión de cohetes contra muros y navegación A* de bots.
 */
class PhysicsAndAiRegressionTest {

    private GameMap createMapWithVerticalWall(int width, int height, int wallX, int thickness, int gapYStart, int gapYEnd) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.setColor(Color.BLACK);
        // Bordes exteriores
        g.fillRect(0, 0, width, 10);
        g.fillRect(0, height - 10, width, 10);
        g.fillRect(0, 0, 10, height);
        g.fillRect(width - 10, 0, 10, height);
        // Muro vertical delgado de 6 px con una abertura opcional
        g.fillRect(wallX, 0, thickness, gapYStart);
        g.fillRect(wallX, gapYEnd, thickness, height - gapYEnd);
        g.dispose();
        return new GameMap(img, new Random(123));
    }

    @Test
    void thinWallIsDetectedInsideSpawnCircle() {
        // Muro vertical de 6 px en x=200..206 (sin hueco)
        GameMap map = createMapWithVerticalWall(400, 400, 200, 6, 0, 0);

        // Un círculo de radio 34 centrado en x=180 se superpone al muro x=200..206 -> DEBE detectarlo
        assertTrue(map.collidesWithCircle(180, 200, 34.0),
                "El escaneo completo del círculo debe detectar muros delgados de 6 px");

        // Verificar que 100 spawns aleatorios nunca caigan tocando un muro
        for (int i = 0; i < 100; i++) {
            Point spawn = map.findRandomFreePosition(34.0, List.of(), 0);
            assertFalse(map.collidesWithCircle(spawn.x, spawn.y, 20.0),
                    "Ningún tanque debe aparecer dentro de un muro");
        }
    }

    @Test
    void bulletsAndLaserDoNotTunnelThroughThinWallWhenFiringPointBlank() {
        GameMap map = createMapWithVerticalWall(400, 400, 200, 6, 0, 0);
        // Tanque pegado justo a la izquierda del muro (x=178, borde derecho en 198, muro en 200..206)
        Tank tank = new TankBuilder()
                .atPosition(178, 200)
                .facingAngle(0.0)
                .withWeapon(new DefaultCannon())
                .build();

        List<Projectile> bullets = tank.fire(map);
        assertEquals(1, bullets.size());
        Projectile b = bullets.get(0);
        assertTrue(b.getX() < 200.0, "La bala debe nacer antes del muro, nunca al otro lado");

        // Simular 10 frames: la bala rebota y jamás debe cruzar x >= 206
        for (int i = 0; i < 10; i++) {
            b.update(0.016, map);
            assertTrue(b.getX() < 200.0, "La bala estándar no debe atravesar el muro");
        }

        // Probar también con el Láser de altísima velocidad (640 px/s)
        tank.equipWeapon(new LaserCannon());
        Projectile laser = tank.fire(map).get(0);
        assertTrue(laser.getX() < 200.0);
        for (int i = 0; i < 10; i++) {
            laser.update(0.016, map);
            assertTrue(laser.getX() < 200.0, "El láser no debe atravesar un muro de 6 px");
        }
    }

    @Test
    void rocketHittingWallEmitsProjectileExplodedEvent() {
        GameEventBus bus = new GameEventBus();
        AtomicBoolean explodedEventFired = new AtomicBoolean(false);
        bus.subscribe((GameEvent evt) -> {
            if (evt.type() == GameEventType.PROJECTILE_EXPLODED) {
                explodedEventFired.set(true);
            }
        });

        GameSession session = new GameSession();
        session.getConfig().setMapNumber(1);
        GameWorld world = new GameWorld(session, bus);
        world.startNewMatch();

        // Equipar cohete al jugador 1 y disparar hacia el borde/muro cercano
        Tank p1 = world.getTanks().get(0);
        p1.equipWeapon(new RocketCannon());
        List<Projectile> rockets = p1.fire(world.getMap());
        assertEquals(1, rockets.size());

        // Inyectar la simulación usando la tecla de disparo hasta que el cohete choque con un muro
        // (avanzamos suficiente tiempo para garantizar impacto en el laberinto 1280x720)
        int fireKey = session.getConfig().getPlayer1Controls().getFireKey();
        world.update(0.016, Set.of(fireKey));
        for (int i = 0; i < 400 && !explodedEventFired.get(); i++) {
            world.update(0.02, Set.of());
        }
        // Si ya había un cohete disparado manualmente fuera de world.projectiles, verificar también con FireCommand
        if (!explodedEventFired.get()) {
            p1.equipWeapon(new RocketCannon());
            world.update(0.016, Set.of(fireKey));
            for (int i = 0; i < 400 && !explodedEventFired.get(); i++) {
                world.update(0.02, Set.of());
            }
        }
        assertTrue(explodedEventFired.get(), "Un cohete que impacta un muro debe emitir PROJECTILE_EXPLODED para sonar");
    }

    @Test
    void gridPathfinderRoutesAroundWallThroughOpening() {
        // Muro vertical en x=250 con pasillo abierto abajo entre y=280..360
        GameMap map = createMapWithVerticalWall(500, 400, 250, 8, 280, 360);
        GridPathfinder pathfinder = new GridPathfinder();

        List<Point> path = pathfinder.findPath(map, 100, 100, 400, 100);
        assertFalse(path.isEmpty(), "A* debe encontrar ruta rodeando el muro");

        // Verificar que la ruta realmente cruza a través del hueco inferior (y > 260 cerca de x=250)
        boolean passedOpening = path.stream().anyMatch(p -> Math.abs(p.x - 250) < 40 && p.y >= 260 && p.y <= 370);
        assertTrue(passedOpening, "La ruta A* debe cruzar por la abertura inferior del muro");
    }

    @Test
    void protrudingCannonBarrelCollidesWithWallInsteadOfClippingThrough() {
        // Muro vertical en x=200..206 (sin abertura)
        GameMap map = createMapWithVerticalWall(400, 400, 200, 6, 0, 0);
        Tank tank = new TankBuilder()
                .atPosition(155, 200)
                .facingAngle(0.0)
                .withWeapon(new LaserCannon()) // Cañón largo: alcance 38.5 px -> punta en x=193.5
                .build();

        assertTrue(tank.canOccupyPose(155, 200, 0.0, map, List.of(tank)));

        // Avanzar hacia el muro: el tanque debe detenerse antes de que la punta del cañón (38.5 px) cruce x=200
        for (int i = 0; i < 40; i++) {
            tank.move(1.0, 0.016, map, List.of(tank));
        }
        double barrelTipX = tank.getX() + tank.getWeaponStrategy().getBarrelTipOffset();
        assertTrue(barrelTipX <= 200.5, "La punta del cañón no debe atravesar el muro (tipX=" + barrelTipX + ")");
    }

    @Test
    void proximityMineCloaksAfterFiveSecondsWhileRemainingArmed() {
        GameMap map = createMapWithVerticalWall(400, 400, 380, 6, 0, 0);
        Tank owner = new TankBuilder().withPlayerId(1).atPosition(100, 100).build();
        Tank enemy = new TankBuilder().withPlayerId(2).atPosition(200, 200).build();

        ProximityMine mine = new ProximityMine(200, 200, owner);
        assertTrue(mine.isVisible());
        assertFalse(mine.isCloaked());

        // Avanzar 5.2 segundos -> debe volverse invisible (camuflada) pero seguir activa y letal
        for (int i = 0; i < 52; i++) {
            mine.update(0.1, map);
        }
        assertTrue(mine.isCloaked(), "La mina debe ocultarse tras 5 segundos");
        assertFalse(mine.isVisible());
        assertFalse(mine.isExpired());
        assertTrue(mine.collidesWith(enemy), "La mina oculta debe detonar cuando un enemigo pasa encima");
    }

    @Test
    void emptyAmmoEmitsRechargeDeniedAndTracksFadeOverTime() {
        GameEventBus bus = new GameEventBus();
        AtomicBoolean emptyAmmoEvent = new AtomicBoolean(false);
        bus.subscribe(evt -> {
            if (evt.type() == GameEventType.WEAPON_RECHARGE_DENIED) {
                emptyAmmoEvent.set(true);
            }
        });

        Tank tank = new TankBuilder().withWeapon(new RocketCannon()).withEventBus(bus).build();
        // Primer disparo lanza el único cohete permitido
        assertEquals(1, tank.fire().size());
        // Pasar cooldown de disparo pero con el cohete aún activo -> debe emitir sin munición
        tank.updateWeapon(0.6);
        assertEquals(0, tank.fire().size());
        assertTrue(emptyAmmoEvent.get(), "Al intentar disparar sin munición debe sonar el aviso de recarga");

        // Verificar desvanecimiento gradual de las huellas de oruga
        TrackMark track = new TrackMark(100, 100, 0.0, 2.0);
        float startAlpha = track.getAlpha();
        track.update(1.0);
        assertTrue(track.getAlpha() < startAlpha && track.getAlpha() > 0.0f);
        track.update(1.1);
        assertTrue(track.isExpired());
    }
}

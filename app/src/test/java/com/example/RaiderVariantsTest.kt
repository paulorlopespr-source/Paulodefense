package com.example
import com.example.game.*
import org.junit.Assert.*
import org.junit.Test
class RaiderVariantsTest {
 @Test fun introductionsAndChallengers() {
  val c=GameConfig()
  val w=c.waves
  assertEquals(4,w.first().enemyCount)
  assertTrue(w.first().enemyKinds.all { it==EnemyKind.BATEDOR })
  assertTrue(w[1].enemyKinds.contains(EnemyKind.RAIDER))
  assertFalse(w.take(2).any { EnemyKind.CAPANGA in it.enemyKinds })
  assertTrue(EnemyKind.CAPANGA in w[2].enemyKinds)
  assertTrue(EnemyKind.RUNNER in w[2].enemyKinds)
  assertTrue(EnemyKind.VETERANO in w[3].enemyKinds)
  assertTrue(w.filter { it.waveNumber>=36 }.all { EnemyKind.VETERANO in it.enemyKinds })
  assertTrue(w.take(19).all { wave -> wave.enemyKinds.none { c.isArmored(it,wave.waveNumber) } })
  assertTrue(w.take(35).all { wave -> GameEngine.buildWaveQueue(wave,c).all { it.shieldHp==0f } })
 }
 @Test fun distinctStrengthAndSpeed() {
  val c=GameConfig()
  val kinds=listOf(EnemyKind.BATEDOR,EnemyKind.RAIDER,EnemyKind.CAPANGA,EnemyKind.RUNNER,EnemyKind.VETERANO)
  val q=GameEngine.buildWaveQueue(c.waves[3].copy(enemyCount=5, enemyKinds=kinds),c)
  assertTrue(q[1].maxHp>q[0].maxHp)
  assertTrue(q[2].maxHp>q[1].maxHp)
  assertTrue(q[4].maxHp>q[2].maxHp)
  assertTrue(q[3].maxHp<q[0].maxHp)
  assertTrue(q[3].speedCellsPerSec>q[0].speedCellsPerSec)
 }
}

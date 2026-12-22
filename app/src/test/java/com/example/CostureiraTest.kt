package com.example
import com.example.game.*
import org.junit.Assert.*
import org.junit.Test
class CostureiraTest {
 @Test fun purchaseRequiresSavingNotPhaseGate(){
  val c=GameConfig();val p=GridPos(3,1);val s=GameEngine.createInitialState(c)
  assertEquals(120,c.towerConfig(TowerType.WATCH).costCoins)
  assertTrue(GameEngine.buildTower(s,p,c,TowerType.WATCH).towers.isEmpty())
  assertEquals(0,GameEngine.buildTower(s.copy(coins=120),p,c,TowerType.WATCH).coins)
  assertEquals(0,GameEngine.buildTower(s.copy(waveNumber=16,coins=120),p,c,TowerType.WATCH).coins)
  for(type in listOf(TowerType.BASIC,TowerType.IMPACT)){
    var a=GameEngine.buildTower(s,p,c,type)
    // A clean wave pays 5 coins per defeated enemy and a 10-coin wave bonus.
    val possible=a.coins+(1..3).sumOf{c.waveFor(it).enemyCount*c.killRewardCoins+c.waveClearBonusCoins}
    assertTrue(possible>=120)
  }
 }
 @Test fun levelsAccuracyRefundAndLegacy(){
  val c=GameConfig();val p=GridPos(3,1)
  var s=GameEngine.buildTower(GameEngine.createInitialState(c).copy(waveNumber=16,coins=400),p,c,TowerType.WATCH)
  assertEquals("Costureira",c.towerConfig(s.towers.single()).label)
  assertEquals(78,(0..99).count{c.shotHits(it,78)})
  val costs=listOf(45,75,110);val dmg=listOf(17f,20f,24f);val cadence=listOf(.27f,.24f,.21f)
  for(i in costs.indices){
   val before=s;s=GameEngine.levelTower(s,p,c);assertEquals(before.coins-costs[i],s.coins)
   assertEquals(dmg[i],c.towerConfig(s.towers.single()).damage,.001f);assertEquals(cadence[i],c.towerConfig(s.towers.single()).fireIntervalSec,.001f)
   assertEquals(s.coins,GameEngine.levelTower(s,p,c).coins)
   assertEquals(before.towers,GameEngine.undoLastAction(s,c).towers)
   assertEquals(s.towers,GameEngine.retryWave(GameEngine.startWave(s,c),c).towers)
   s=GameEngine.advanceToNextWave(s.copy(phase=GamePhase.WAVE_CLEAR),c)
  }
  assertEquals(350,c.towerInvestment(s.towers.single()))
  assertEquals(400,GameEngine.advanceToNextWave(s.copy(waveNumber=25,phase=GamePhase.WAVE_CLEAR),c).coins)
  val old=Tower("old",p,upgrade=TowerUpgrade.DAMAGE,type=TowerType.WATCH,legacyVigia=true)
  assertEquals(.60f,c.towerConfig(old).fireIntervalSec,.001f);assertEquals(100,c.towerConfig(old).accuracy)
  assertEquals(125,c.towerInvestment(old));assertNull(c.nextLevelCost(old))
 }
 @Test fun robotsResistBasicsButHumansDoNot(){
  val c=GameConfig();val p=GridPos(3,1);val basic=Tower("b",p);val rapid=Tower("c",p,type=TowerType.WATCH)
  assertEquals(1f,c.enemyDamageFactor(basic,EnemyKind.RAIDER,95),.001f)
  assertTrue(c.enemyDamageFactor(basic,EnemyKind.MECHA,80)<c.enemyDamageFactor(rapid,EnemyKind.MECHA,80))
  assertTrue(c.enemyDamageFactor(basic,EnemyKind.ROBOT,90)<c.enemyDamageFactor(basic,EnemyKind.ROBOT,20))
 }

 @Test fun accuracySpeedParityAndNoHardGate(){
  val c=GameConfig();val p=GridPos(3,1)
  val s=GameEngine.buildTower(GameEngine.createInitialState(c).copy(waveNumber=16,coins=120),p,c,TowerType.WATCH)
  fun finish(fast:Boolean):GameState{
    var a=GameEngine.startWave(s.copy(isFastSpeed=fast),c)
    repeat(4000){if(a.phase==GamePhase.WAVE_RUNNING)a=GameEngine.stepSimulation(a,.02f,c)}
    return a
  }
  val normal=finish(false);val fast=finish(true)
  assertEquals(normal.coins,fast.coins);assertEquals(normal.coreHp,fast.coreHp)
  assertEquals(normal.lastWaveSummary,fast.lastWaveSummary)
  assertTrue(c.enemyDamageFactor(s.towers.single(),EnemyKind.ROBOT,95)>0f)
  assertEquals(c.enemyDamageFactor(s.towers.single(),EnemyKind.ROBOT,30),c.enemyDamageFactor(s.towers.single(),EnemyKind.ROBOT,29),.001f)
 }
}

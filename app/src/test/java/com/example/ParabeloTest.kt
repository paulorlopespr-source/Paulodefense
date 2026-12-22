package com.example
import com.example.game.*
import org.junit.Assert.*
import org.junit.Test
class ParabeloTest {
 private val c=GameConfig()
 private val p=GridPos(3,1)
 @Test fun levelsCostsUndoRetryAndRefund(){
  var s=GameEngine.buildTower(GameEngine.createInitialState(c).copy(coins=300),p,c)
  assertEquals("Parabelo",c.towerConfig(TowerType.BASIC).label)
  val costs=listOf(25,45,70);val dmg=listOf(15f,18f,22f);val intervals=listOf(.55f,.50f,.45f)
  for(i in costs.indices){
   val before=s;s=GameEngine.levelTower(s,p,c)
   assertEquals(before.coins-costs[i],s.coins);assertEquals(i+2,s.towers.single().level)
   assertEquals(dmg[i],c.towerConfig(s.towers.single()).damage,.001f)
   assertEquals(intervals[i],c.towerConfig(s.towers.single()).fireIntervalSec,.001f)
   assertEquals(2.65f,c.towerConfig(s.towers.single()).rangeCells,.001f)
   assertEquals(s.coins,GameEngine.levelTower(s,p,c).coins)
   val back=GameEngine.undoLastAction(s,c);assertEquals(before.towers,back.towers);assertEquals(before.coins,back.coins)
   assertEquals(s.towers,GameEngine.retryWave(GameEngine.startWave(s,c),c).towers)
   s=GameEngine.advanceToNextWave(s.copy(phase=GamePhase.WAVE_CLEAR),c)
  }
  assertEquals(4,s.towers.single().level);assertEquals(110,s.coins)
  assertEquals(190,c.towerInvestment(s.towers.single()))
  assertEquals(4,GameEngine.levelTower(s,p,c).towers.single().level)
  val stage=GameEngine.advanceToNextWave(s.copy(waveNumber=5,phase=GamePhase.WAVE_CLEAR),c)
  assertEquals(300,stage.coins);assertTrue(stage.towers.isEmpty())
 }
 @Test fun noUpgradeWhileRunningPoorOrWrongType(){
  val s=GameEngine.buildTower(GameEngine.createInitialState(c),p,c)
  assertEquals(s.towers,GameEngine.levelTower(s.copy(coins=24),p,c).towers)
  val running=GameEngine.startWave(s,c);assertEquals(running.towers,GameEngine.levelTower(running,p,c).towers)
  val other=GameEngine.buildTower(GameEngine.createInitialState(c),p,c,TowerType.WATCH)
  assertEquals(other.towers,GameEngine.levelTower(other,p,c).towers)
 }
 @Test fun deterministicAccuracyAndSpeed(){
  assertEquals(85,c.towerConfig(TowerType.BASIC).accuracy)
  assertEquals(85,(0..99).count{c.shotHits(it,85)})
  val s=GameEngine.levelTower(GameEngine.buildTower(GameEngine.createInitialState(c),p,c),p,c)
  fun finish(fast:Boolean):GameState{
   var a=GameEngine.startWave(s.copy(isFastSpeed=fast),c)
   repeat(2000){if(a.phase==GamePhase.WAVE_RUNNING)a=GameEngine.stepSimulation(a,.02f,c)}
   return a
  }
  val normal=finish(false);val fast=finish(true)
  assertEquals(normal.lastWaveSummary,fast.lastWaveSummary);assertEquals(normal.coins,fast.coins);assertEquals(normal.coreHp,fast.coreHp)
 }
 @Test fun legacyUpgradeAndDiscountRefund(){
  val legacy=c.copy(towerCostCoins=30)
  val old=GameEngine.upgradeTower(GameEngine.buildTower(GameEngine.createInitialState(legacy),p,legacy),p,TowerUpgrade.SLOW,legacy)
  val leveled=GameEngine.levelTower(old,p,c)
  assertEquals(TowerUpgrade.SLOW,leveled.towers.single().upgrade);assertEquals(80,c.towerInvestment(leveled.towers.single()))
  assertEquals(100,GameEngine.advanceToNextWave(leveled.copy(waveNumber=5,phase=GamePhase.WAVE_CLEAR),c).coins)
 }
}

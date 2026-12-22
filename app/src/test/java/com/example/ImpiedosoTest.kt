package com.example
import com.example.game.*
import org.junit.Assert.*
import org.junit.Test
class ImpiedosoTest{
 private val c=GameConfig();private val p=GridPos(3,1)
 @Test fun premiumLevelsUnlockAndRefund(){
  val initial=GameEngine.createInitialState(c).copy(coins=1500)
  assertTrue(GameEngine.buildTower(initial,p,c,TowerType.IMPIEDOSO).towers.isEmpty())
  var s=GameEngine.buildTower(initial.copy(waveNumber=30),p,c,TowerType.IMPIEDOSO)
  assertEquals(350,c.towerConfig(s.towers.single()).costCoins)
  for(i in 0..2){
   val old=s;s=GameEngine.levelTower(s,p,c)
   assertEquals(old.coins-listOf(150,240,350)[i],s.coins)
   assertEquals(listOf(78f,98f,125f)[i],c.towerConfig(s.towers.single()).damage,.001f)
   assertEquals(listOf(1.4f,1.6f,1.8f)[i],c.impiedosoArea(s.towers.single().level),.001f)
   assertEquals(old.towers,GameEngine.undoLastAction(s,c).towers)
   assertEquals(s.towers,GameEngine.retryWave(GameEngine.startWave(s,c),c).towers)
   s=GameEngine.advanceToNextWave(s.copy(phase=GamePhase.WAVE_CLEAR),c)
  }
  assertEquals(1090,c.towerInvestment(s.towers.single()))
  assertEquals(1500,GameEngine.advanceToNextWave(s.copy(waveNumber=35,phase=GamePhase.WAVE_CLEAR),c).coins)
 }
 @Test fun shieldsStart36AndSolarPremiumMoreEffective(){
  assertTrue((1..35).all{w->GameEngine.buildWaveQueue(c.waveFor(w),c).all{it.shieldHp==0f}})
  assertTrue(GameEngine.buildWaveQueue(c.waveFor(36),c).any{it.shieldHp>0f})
  val enemy=ActiveEnemy("shield",100f,100f,0f,1,5,0f,shieldHp=100f,maxShieldHp=100f)
  val basic=Tower("b",p);val solar=Tower("s",p,type=TowerType.IMPACT);val premium=Tower("i",p,type=TowerType.IMPIEDOSO)
  val a=c.damageThroughShield(enemy,20f,basic,36);val b=c.damageThroughShield(enemy,20f,solar,36);val i=c.damageThroughShield(enemy,20f,premium,36)
  assertEquals(100f,a.hp,.001f);assertEquals(100f,b.hp,.001f);assertEquals(100f,i.hp,.001f)
  assertTrue(i.shieldHp<b.shieldHp&&b.shieldHp<a.shieldHp)
  val breakShield=c.damageThroughShield(enemy,100f,solar,36)
  assertEquals(0f,breakShield.shieldHp,.001f);assertTrue(breakShield.hp<100f)
  assertEquals(a.shieldHp,c.damageThroughShield(enemy.copy(armorWeakening=mapOf(55 to 2f)),20f,basic,36).shieldHp,.001f)
 }
 private fun scenario():GameState{
  val s=GameEngine.buildTower(GameEngine.createInitialState(c).copy(coins=500,waveNumber=30),p,c,TowerType.IMPIEDOSO)
  return s.copy(phase=GamePhase.WAVE_RUNNING,activeEnemies=listOf(
    ActiveEnemy("near1",100f,100f,0f,1,5,2f),ActiveEnemy("near2",100f,100f,0f,1,5,2.4f),
    ActiveEnemy("other",100f,100f,0f,1,5,0f)))
 }
 @Test fun areaBurnNoStackAndSpeedParity(){
  val s=scenario();val after=GameEngine.stepSimulation(s,.01f,c)
  assertEquals(1,after.burnZones.size);assertEquals(40f,after.activeEnemies.first{it.id=="near1"}.hp,.001f)
  assertEquals(40f,after.activeEnemies.first{it.id=="near2"}.hp,.001f)
  assertEquals(100f,after.activeEnemies.first{it.id=="other"}.hp,.001f)
  assertEquals(5,after.activeEnemies.first{it.id=="near1"}.burnDps)
  fun run(fast:Boolean,steps:Int):GameState{var a=s.copy(isFastSpeed=fast);repeat(steps){a=GameEngine.stepSimulation(a,.02f,c)};return a}
  assertEquals(run(false,50).activeEnemies,run(true,25).activeEnemies)
  val zones=listOf(BurnZone(2f,2f,2f,5,1f),BurnZone(2f,2f,2f,5,1f))
  var b=s.copy(towers=emptyList(),burnZones=zones,activeEnemies=listOf(s.activeEnemies.first()))
  repeat(50){b=GameEngine.stepSimulation(b,.02f,c)}
  assertEquals(95f,b.activeEnemies.single().hp,.08f)
 }
}

package com.example
import com.example.game.*
import org.junit.Assert.*
import org.junit.Test
class BoitataTest{
 private val c=GameConfig()
 private val p=GridPos(1,1)
 @Test fun levelsRefundAndOncePerWave(){
  var s=GameEngine.buildTower(GameEngine.createInitialState(c).copy(coins=500),p,c,TowerType.BOITATA)
  assertEquals(150,c.towerConfig(TowerType.BOITATA).costCoins);assertEquals(0f,c.towerConfig(TowerType.BOITATA).damage,.001f)
  assertTrue(GameEngine.buildTower(GameEngine.createInitialState(c),p,c,TowerType.BOITATA).towers.isEmpty())
  for(i in 0..2){
   val old=s;s=GameEngine.levelTower(s,p,c)
   assertEquals(listOf(2.3f,2.8f,3.3f)[i],c.towerConfig(s.towers.single()).rangeCells,.001f)
   assertEquals(old.coins-listOf(50,75,105)[i],s.coins)
   assertEquals(s.coins,GameEngine.levelTower(s,p,c).coins)
   assertEquals(old.towers,GameEngine.undoLastAction(s,c).towers)
   assertEquals(s.towers,GameEngine.retryWave(GameEngine.startWave(s,c),c).towers)
   s=GameEngine.advanceToNextWave(s.copy(phase=GamePhase.WAVE_CLEAR),c)
  }
  assertEquals(380,c.towerInvestment(s.towers.single()))
  assertEquals(500,GameEngine.advanceToNextWave(s.copy(waveNumber=5,phase=GamePhase.WAVE_CLEAR),c).coins)
 }
 private fun scenario(two:Boolean=false):GameState{
  val one=GameEngine.buildTower(GameEngine.createInitialState(c).copy(coins=300),p,c,TowerType.BOITATA)
  val base=if(two)GameEngine.buildTower(one,GridPos(3,1),c,TowerType.BOITATA)else one
  return base.copy(phase=GamePhase.WAVE_RUNNING,pendingEnemies=emptyList(),
   activeEnemies=listOf(ActiveEnemy("e1",100f,100f,0f,1,5,2f)))
 }
 @Test fun expandingPulseNoDamageNoStack(){
  fun advance(s:GameState,steps:Int):GameState{
   var a=s;repeat(steps){a=GameEngine.stepSimulation(a,.02f,c)};return a
  }
  val early=advance(scenario(),10)
  assertEquals(0f,early.activeEnemies.single().supportSlowRemainingSec,.001f)
  val one=advance(scenario(),40);val two=advance(scenario(true),40)
  assertTrue(one.activeEnemies.single().supportSlowRemainingSec>1f)
  assertEquals(100f,one.activeEnemies.single().hp,.001f)
  assertEquals(100f,two.activeEnemies.single().hp,.001f)
  assertEquals(one.activeEnemies.single().supportSlowRemainingSec,two.activeEnemies.single().supportSlowRemainingSec,.02f)
  assertTrue(one.projectiles.isEmpty())
  val expired=advance(one,110)
  assertEquals(0f,expired.activeEnemies.single().supportSlowRemainingSec,.03f)
 }
 @Test fun speedParityAndStrongestSlow(){
  val s=scenario(true)
  fun run(fast:Boolean,steps:Int):GameState{
   var a=s.copy(isFastSpeed=fast);repeat(steps){a=GameEngine.stepSimulation(a,.02f,c)};return a
  }
  assertEquals(run(false,40).activeEnemies,run(true,20).activeEnemies)
  val slow=s.copy(activeEnemies=listOf(s.activeEnemies.single().copy(speedCellsPerSec=1f,slowRemainingSec=1f,supportSlowRemainingSec=1f)))
  val next=GameEngine.stepSimulation(slow,.02f,c)
  assertEquals(2.014f,next.activeEnemies.single().pathProgress,.0001f)
 }

 @Test fun armorStartsAtGlobal20(){
  val t=Tower("b",p)
  for(w in 1..19){
   assertFalse(c.waveFor(w).enemyKinds.contains(EnemyKind.ARMORED))
   assertEquals(1f,c.enemyDamageFactor(t,EnemyKind.ROBOT,w),.001f)
  }
  assertTrue(c.waveFor(20).enemyKinds.contains(EnemyKind.ARMORED))
  assertTrue(c.enemyDamageFactor(t,EnemyKind.ARMORED,20)<1f)
 }
}

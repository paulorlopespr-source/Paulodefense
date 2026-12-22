package com.example
import com.example.game.*
import org.junit.Assert.*
import org.junit.Test
class CarcaraTest{
 private val c=GameConfig();private val p=GridPos(3,1)
 @Test fun costlyLevelsMarkCountAccuracyAndRefund(){
  var s=GameEngine.buildTower(GameEngine.createInitialState(c).copy(coins=700),p,c,TowerType.CARCARA)
  assertEquals(110,c.towerConfig(TowerType.CARCARA).costCoins);assertEquals(0f,c.towerConfig(TowerType.CARCARA).damage,.001f)
  assertTrue(GameEngine.buildTower(GameEngine.createInitialState(c),p,c,TowerType.CARCARA).towers.isEmpty())
  for(i in 0..2){
   val old=s;s=GameEngine.levelTower(s,p,c)
   assertEquals(old.coins-listOf(90,150,220)[i],s.coins)
   assertEquals(i+2,c.carcaraMarkCount(s.towers.single().level))
   assertEquals(listOf(15,20,25)[i],c.carcaraCritChance(s.towers.single().level))
   assertEquals(old.towers,GameEngine.undoLastAction(s,c).towers)
   assertEquals(s.coins,GameEngine.levelTower(s,p,c).coins)
   assertEquals(s.towers,GameEngine.retryWave(GameEngine.startWave(s,c),c).towers)
   s=GameEngine.advanceToNextWave(s.copy(phase=GamePhase.WAVE_CLEAR),c)
  }
  assertEquals(570,c.towerInvestment(s.towers.single()))
  assertEquals(700,GameEngine.advanceToNextWave(s.copy(waveNumber=5,phase=GamePhase.WAVE_CLEAR),c).coins)
 }
 private fun scene(level:Int):GameState{
  val a=GameEngine.buildTower(GameEngine.createInitialState(c).copy(coins=300),p,c,TowerType.CARCARA)
  val enemies=(1..5).map{i->ActiveEnemy("e$i",100f,100f,0f,1,5,2f+i*.15f)}+
    ActiveEnemy("outside",100f,100f,0f,1,5,8.5f)
  return a.copy(phase=GamePhase.WAVE_RUNNING,towers=a.towers.map{it.copy(level=level)},activeEnemies=enemies)
 }
 @Test fun distinctTargetsInsideRadiusNoDamage(){
  for(level in 1..4){
   val s=GameEngine.stepSimulation(scene(level),.02f,c)
   assertEquals(level,s.towers.single().markedEnemyIds.size)
   assertFalse("outside" in s.towers.single().markedEnemyIds)
   assertTrue(s.activeEnemies.all{it.hp==100f});assertTrue(s.projectiles.isEmpty())
   assertEquals(s.towers.single().markedEnemyIds,GameEngine.stepSimulation(scene(level),.02f,c).towers.single().markedEnemyIds)
  }
 }
 @Test fun deterministicCriticalOnlyMarkedAndSpeedParity(){
  assertFalse(c.criticalHit(1,"a","b",1,0))
  val hits=(0..999).count{c.criticalHit(1,"a","b",it,25)}
  assertTrue(hits in 180..320)
  val initial=scene(4)
  fun run(fast:Boolean,steps:Int):GameState{var a=initial.copy(isFastSpeed=fast);repeat(steps){a=GameEngine.stepSimulation(a,.02f,c)};return a}
  assertEquals(run(false,40).towers.single().markedEnemyIds,run(true,20).towers.single().markedEnemyIds)
  assertEquals(run(false,40).activeEnemies,run(true,20).activeEnemies)
  // Find a deterministic crit shot index for one marked target, but no crit on unmarked.
  val target=initial.activeEnemies.first()
  val attack=Tower("test",GridPos(1,1))
  val ordinal=(0..999).first{c.shotHits(it,85)&&c.criticalHit(1,attack.id,target.id,it,25)}
  val carcara=initial.towers.single().copy(markedEnemyIds=setOf(target.id),markRemainingSec=1f)
  val s=initial.copy(towers=listOf(attack.copy(shotsFired=ordinal),carcara),activeEnemies=listOf(target))
  val crit=GameEngine.stepSimulation(s,.01f,c)
  assertTrue(crit.projectiles.single().critical)
  assertEquals(82f,crit.activeEnemies.single().hp,.001f)
  val unmarked=GameEngine.stepSimulation(s.copy(towers=listOf(attack.copy(shotsFired=ordinal))),.01f,c)
  assertFalse(unmarked.projectiles.single().critical)
  assertEquals(88f,unmarked.activeEnemies.single().hp,.001f)
 }

 @Test fun overlapPrefersUnmarkedAndPopulationGrows(){
  val initial=scene(2)
  val second=initial.towers.single().copy(id="second",pos=GridPos(2,1))
  val run=GameEngine.stepSimulation(initial.copy(towers=initial.towers+second),.02f,c)
  assertEquals(2,run.towers[0].markedEnemyIds.size)
  assertEquals(2,run.towers[1].markedEnemyIds.size)
  assertTrue(run.towers[0].markedEnemyIds.intersect(run.towers[1].markedEnemyIds).isEmpty())
  assertEquals(4,c.waveFor(1).enemyCount)
  assertEquals(12,c.waveFor(31).enemyCount)
  assertEquals(32,c.waveFor(95).enemyCount)
  assertTrue((31..94).all{c.waveFor(it).enemyCount<=c.waveFor(it+1).enemyCount})
  assertTrue((31..94).all{c.waveFor(it+1).enemyCount-c.waveFor(it).enemyCount<=1})
 }
}

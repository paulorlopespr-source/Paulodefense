package com.example
import com.example.game.*
import org.junit.Assert.*
import org.junit.Test
class CaiporaTest{
 private val c=GameConfig();private val p=GridPos(1,1)
 @Test fun costlyLevelsAndRefund(){
  var s=GameEngine.buildTower(GameEngine.createInitialState(c).copy(coins=500),p,c,TowerType.CAIPORA)
  assertEquals(180,c.towerConfig(TowerType.CAIPORA).costCoins)
  assertTrue(GameEngine.buildTower(GameEngine.createInitialState(c),p,c,TowerType.CAIPORA).towers.isEmpty())
  for(i in 0..2){
   val old=s;s=GameEngine.levelTower(s,p,c)
   assertEquals(old.coins-listOf(65,95,135)[i],s.coins)
   assertEquals(listOf(2.2f,2.6f,3f)[i],c.towerConfig(s.towers.single()).rangeCells,.001f)
   assertEquals(listOf(35,45,55)[i],c.caiporaWeakening(s.towers.single().level))
   assertEquals(old.towers,GameEngine.undoLastAction(s,c).towers)
   assertEquals(s.coins,GameEngine.levelTower(s,p,c).coins)
   assertEquals(s.towers,GameEngine.retryWave(GameEngine.startWave(s,c),c).towers)
   s=GameEngine.advanceToNextWave(s.copy(phase=GamePhase.WAVE_CLEAR),c)
  }
  assertEquals(475,c.towerInvestment(s.towers.single()))
  assertEquals(500,GameEngine.advanceToNextWave(s.copy(waveNumber=5,phase=GamePhase.WAVE_CLEAR),c).coins)
 }
 private fun scenario(wave:Int,kind:EnemyKind):GameState{
  val a=GameEngine.buildTower(GameEngine.createInitialState(c).copy(coins=500),p,c,TowerType.CAIPORA)
  val b=GameEngine.buildTower(a,GridPos(3,1),c,TowerType.CAIPORA)
  return b.copy(waveNumber=wave,phase=GamePhase.WAVE_RUNNING,towers=b.towers.mapIndexed{i,t->t.copy(level=if(i==0)4 else 2)},
   activeEnemies=listOf(ActiveEnemy("enemy",100f,100f,0f,1,5,2f,kind=kind)))
 }
 @Test fun armoredOnlyStrongestAndNoDamage(){
  fun run(w:Int,kind:EnemyKind):GameState{var a=scenario(w,kind);repeat(40){a=GameEngine.stepSimulation(a,.02f,c)};return a}
  assertEquals(0,run(19,EnemyKind.ROBOT).activeEnemies.single().armorWeakeningPercent)
  assertEquals(0,run(20,EnemyKind.RAIDER).activeEnemies.single().armorWeakeningPercent)
  val effect=run(20,EnemyKind.ROBOT).activeEnemies.single()
  assertEquals(55,effect.armorWeakeningPercent);assertEquals(100f,effect.hp,.001f);assertFalse(effect.isSlowed)
  val ordinary=Tower("attack",p);val normal=c.enemyDamageFactor(ordinary,EnemyKind.ROBOT,20)
  assertEquals(normal+(1-normal)*.55f,c.enemyDamageFactor(ordinary,EnemyKind.ROBOT,20,55),.001f)
 }
 @Test fun sameEffectAtBothSpeedsAndWeakerNeverExtendsStronger(){
  val s=scenario(20,EnemyKind.ARMORED)
  fun run(fast:Boolean,steps:Int):GameState{var a=s.copy(isFastSpeed=fast);repeat(steps){a=GameEngine.stepSimulation(a,.02f,c)};return a}
  assertEquals(run(false,40).activeEnemies,run(true,20).activeEnemies)
  var a=s.copy(towers=emptyList(),activeEnemies=listOf(s.activeEnemies.single().copy(armorWeakening=mapOf(55 to .1f,25 to 2f))))
  repeat(10){a=GameEngine.stepSimulation(a,.02f,c)}
  assertEquals(25,a.activeEnemies.single().armorWeakeningPercent)
 }
}

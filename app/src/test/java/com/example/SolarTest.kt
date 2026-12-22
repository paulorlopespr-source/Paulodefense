package com.example
import com.example.game.*
import org.junit.Assert.*
import org.junit.Test
class SolarTest{
 @Test fun costsLevelsAccuracyBeamAndRefund(){
  val c=GameConfig();val p=GridPos(1,1)
  var s=GameEngine.buildTower(GameEngine.createInitialState(c).copy(coins=400),p,c,TowerType.IMPACT)
  assertEquals("Papo Amarelo Solar",c.towerConfig(TowerType.IMPACT).label)
  assertEquals(95,(0..99).count {c.shotHits(it,c.towerConfig(TowerType.IMPACT).accuracy)})
  val costs=listOf(35,60,90);val dmg=listOf(26f,33f,40f);val cadence=listOf(.83f,.76f,.7f)
  for(i in costs.indices){
   val prev=s;s=GameEngine.levelTower(s,p,c)
   assertEquals(prev.coins-costs[i],s.coins);assertEquals(dmg[i],c.towerConfig(s.towers.single()).damage,.001f)
   assertEquals(cadence[i],c.towerConfig(s.towers.single()).fireIntervalSec,.001f)
   assertEquals(s.coins,GameEngine.levelTower(s,p,c).coins)
   val undo=GameEngine.undoLastAction(s,c);assertEquals(prev.coins,undo.coins)
   val running=GameEngine.stepSimulation(GameEngine.startWave(s,c),.03f,c)
   assertEquals(TowerType.IMPACT,running.projectiles.first().towerType)
   assertTrue(running.projectiles.first().hit)
   s=GameEngine.advanceToNextWave(s.copy(phase=GamePhase.WAVE_CLEAR),c)
  }
  assertEquals(255,c.towerInvestment(s.towers.single()))
  assertEquals(400,GameEngine.advanceToNextWave(s.copy(waveNumber=5,phase=GamePhase.WAVE_CLEAR),c).coins)
 }
}

package com.example
import com.example.game.*
import org.junit.Assert.*
import org.junit.Test
class BlockBudgetTest {
 @Test fun twoInitialThenEvenLocalWavesOnly(){
  val c=GameConfig()
  for(stage in 1..10){
    val initial=if(stage==1)1 else 6+(stage-2)*10
    val count=if(stage==1)5 else 10
    val grants=(initial until initial+count).map{c.blocksGrantedAfter(it)}
    assertEquals(if(stage==1)4 else 6,c.startingBlocks+grants.sum())
    assertEquals(0,grants.last())
    for(i in grants.indices)assertEquals(if((i+1)%2==0&&i+1<count)1 else 0,grants[i])
  }
 }
 @Test fun retryUndoSingleGrantAndReset(){
  val c=GameConfig()
  val s=GameEngine.createInitialState(c).copy(waveNumber=2,blocksRemaining=0)
  val completed=s.copy(phase=GamePhase.WAVE_CLEAR)
  val next=GameEngine.advanceToNextWave(completed,c)
  assertEquals(1,next.blocksRemaining)
  assertEquals(next,GameEngine.advanceToNextWave(next,c))
  val placed=GameEngine.placeBlock(next,GridPos(3,2),c)
  val retry=GameEngine.retryWave(GameEngine.startWave(placed,c),c)
  assertEquals(0,retry.blocksRemaining)
  assertEquals(1,GameEngine.undoLastAction(retry,c).blocksRemaining)
  val old=placed.copy(waveNumber=5,phase=GamePhase.WAVE_CLEAR,blocksRemaining=8)
  val new=GameEngine.advanceToNextWave(old,c)
  assertEquals(2,new.blocksRemaining);assertTrue(new.placedBlocks.isEmpty())
 }
}

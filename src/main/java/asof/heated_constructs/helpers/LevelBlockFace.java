package asof.heated_constructs.helpers;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// stores a blockpos and a direction, for keeping track of a specific face of a block
// implements hashing and equals and stuff for use in sets..
public class LevelBlockFace {
    Level level;
    BlockPos pos;
    Direction face;

    public Level getLevel() {
        return level;
    }
    public BlockPos getPos() {
        return pos;
    }
    public Direction getFace() {
        return face;
    }

    public BlockEntity getBlockEntity(){
        return level.getBlockEntity(pos);
    }
    public BlockState getBlockState(){
        return level.getBlockState(pos);
    }

    public LevelBlockFace(Level level, BlockPos pos, Direction face) {
        this.level = level;
        this.pos = pos;
        this.face = face;
    }

    public LevelBlockFace getRelative(){
        return getRelative(1);
    }

    public LevelBlockFace getRelative(int i){
        return new LevelBlockFace(
                level,
                pos.relative(face,i),
                this.face
        );
    }

    // without a distance, this refers to the block face that's directly against this face.
    public LevelBlockFace getOpposite(){
        return getOpposite(0);
    }

    public LevelBlockFace getOpposite(int i){
        return new LevelBlockFace(
                level,
                pos.relative(face,i+1),
                this.face.getOpposite()
        );
    }

    @Override
    public int hashCode() {
        return this.face.hashCode() + this.pos.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if(obj instanceof LevelBlockFace blockFace){
            return (blockFace.face == this.face) && (this.pos.equals(blockFace.pos));
        }
        return false;
    }
}

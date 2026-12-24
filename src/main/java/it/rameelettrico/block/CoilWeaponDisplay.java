package it.rameelettrico.block;

import com.mojang.math.Transformation;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** L'arma che galleggia tra i due perni: un'entità item display tenuta allineata a quella appoggiata sulla bobina. */
final class CoilWeaponDisplay {
	private static final String TAG = "rame_elettrico_tesla";

	private final TeslaCoilBlockEntity coil;
	private float spin;
	private Display.@Nullable ItemDisplay display;

	CoilWeaponDisplay(TeslaCoilBlockEntity coil) {
		this.coil = coil;
	}

	void tick(ServerLevel sl) {
		if (coil.weapon.isEmpty()) {
			if (display != null || sl.getGameTime() % 40 == 0) remove(sl);
			return;
		}
		if (display == null || display.isRemoved()) sync(sl);
		if (display == null) return;
		// l'arma resta di fronte tra i perni e ondeggia di 25 gradi (più veloce mentre si carica): così non li tocca mai
		float speed = coil.t > 0 && !coil.burn && coil.t < TeslaCoilBlockEntity.BURST ? 0.06F + 0.3F * coil.progress() : 0.05F;
		spin += speed;
		display.setYRot((float) Math.sin(spin) * 25F);
		Vec3 p = coil.weaponPos();
		double bob = Math.sin(sl.getGameTime() * 0.12) * 0.04;
		display.setPos(p.x, p.y + bob, p.z);
		if (coil.t > 0 && coil.t % 10 == 0) display.setItemStack(coil.weapon.copy());
	}

	private List<Display.ItemDisplay> findDisplays(ServerLevel sl) {
		return sl.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(coil.getBlockPos()).inflate(0.5, 1.5, 0.5), e -> e.entityTags().contains(TAG));
	}

	void sync(ServerLevel sl) {
		if (coil.weapon.isEmpty()) {
			remove(sl);
			return;
		}
		if (display == null || display.isRemoved()) {
			List<Display.ItemDisplay> found = findDisplays(sl);
			display = found.isEmpty() ? null : found.get(0);
			for (int i = 1; i < found.size(); i++) found.get(i).discard();
		}
		if (display == null) {
			Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
			if (d == null) return;
			Vec3 p = coil.weaponPos();
			d.snapTo(p.x, p.y, p.z);
			d.addTag(TAG);
			d.setItemTransform(ItemDisplayContext.FIXED);
			d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.5F, 0.5F, 0.5F), new Quaternionf()));
			d.setPosRotInterpolationDuration(2);
			sl.addFreshEntity(d);
			display = d;
		}
		display.setItemStack(coil.weapon.copy());
		// bobine piazzate prima: rimpicciolisci l'arma alla nuova misura
		display.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.5F, 0.5F, 0.5F), new Quaternionf()));
	}

	void remove(ServerLevel sl) {
		if (display != null) display.discard();
		display = null;
		for (Display.ItemDisplay d : findDisplays(sl)) d.discard();
	}
}

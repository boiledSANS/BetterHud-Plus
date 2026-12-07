// BetterHud 1.14.1 (nms v1_21_R7) 포크 패치:
// 보여줄 HUD가 없으면(빈 컴포넌트) 보스바를 클라이언트에서 지우고, 다시 생기면 새로 추가한다.
// 숨긴 동안엔 그 보스바로 패킷을 안 보냄 (없는 보스바에 업데이트가 가면 클라이언트가 튕김).
// 원본 Kotlin 기준으로는 NMSImpl.PlayerBossBar.update() 를 아래처럼 바꾼 것과 같음:
//   val bossBar = HudBossBar(uuid, component, color); last = bossBar
//   if (component === Component.empty()) { if (!hidden) { hidden = true; listener.send(createRemovePacket(uuid)) }; return }
//   if (hidden) { hidden = false; listener.send(createAddPacket(bossBar)); return }
//   listener.send(createUpdateNamePacket(bossBar))
// 사용: java PatchBossBar.java <공식 BetterHud-bukkit-1.14.1.jar> <출력 jar>  (JDK 24+)
import java.lang.classfile.*;
import java.lang.constant.*;
import java.net.URI;
import java.nio.file.*;
import java.util.Map;
import static java.lang.constant.ConstantDescs.*;

public class PatchBossBar {
    static final String P = "kr/toxicity/hud/nms/v1_21_R7/NMSImpl$";
    static ClassDesc cd(String internal) { return ClassDesc.ofInternalName(internal); }

    public static void main(String[] a) throws Exception {
        ClassDesc self = cd(P + "PlayerBossBar"), hud = cd(P + "HudBossBar");
        ClassDesc uuid = cd("java/util/UUID"), comp = cd("net/kyori/adventure/text/Component");
        ClassDesc color = cd("net/kyori/adventure/bossbar/BossBar$Color");
        ClassDesc conn = cd("net/minecraft/server/network/PlayerConnection");
        ClassDesc packet = cd("net/minecraft/network/protocol/Packet");
        ClassDesc boss = cd("net/minecraft/network/protocol/game/PacketPlayOutBoss");
        ClassDesc battle = cd("net/minecraft/world/BossBattle");
        MethodTypeDesc fromBattle = MethodTypeDesc.of(boss, battle), fromUuid = MethodTypeDesc.of(boss, uuid);
        MethodTypeDesc send = MethodTypeDesc.of(CD_void, packet);

        ClassFile cf = ClassFile.of();
        Path out = Path.of(a[1]).toAbsolutePath();
        Files.copy(Path.of(a[0]), out, StandardCopyOption.REPLACE_EXISTING);
        FileSystem jar = FileSystems.newFileSystem(URI.create("jar:" + out.toUri()), Map.of());
        Path entry = jar.getPath("kr/toxicity/hud/nms/v1_21_R7/NMSImpl$PlayerBossBar.class");
        ClassModel model = cf.parse(Files.readAllBytes(entry));
        if (model.fields().stream().anyMatch(f -> f.fieldName().equalsString("hb$hidden"))) throw new IllegalStateException("already patched");
        boolean[] patched = {false};
        byte[] bytes = cf.transformClass(model, ((ClassTransform) (cb, ce) -> {
            if (ce instanceof MethodModel m && m.methodName().equalsString("update")
                    && m.methodType().equalsString("(Lnet/kyori/adventure/bossbar/BossBar$Color;Lnet/kyori/adventure/text/Component;)V")) {
                patched[0] = true;
                cb.withMethod("update", MethodTypeDesc.of(CD_void, color, comp), m.flags().flagsMask(), mb -> mb.withCode(c -> {
                    Label show = c.newLabel(), update = c.newLabel(), ret = c.newLabel();
                    // val bossBar = HudBossBar(uuid, component, color); last = bossBar
                    c.new_(hud).dup().aload(0).getfield(self, "uuid", uuid).aload(2).aload(1)
                     .invokespecial(hud, INIT_NAME, MethodTypeDesc.of(CD_void, uuid, comp, color)).astore(3);
                    c.aload(0).aload(3).putfield(self, "last", hud);
                    // if (component === Component.empty())
                    c.aload(2).invokestatic(comp, "empty", MethodTypeDesc.of(cd("net/kyori/adventure/text/TextComponent")), true).if_acmpne(show); // empty() 는 TextComponent 반환
                    c.aload(0).getfield(self, "hb$hidden", CD_boolean).ifne(ret);
                    c.aload(0).iconst_1().putfield(self, "hb$hidden", CD_boolean);
                    c.aload(0).getfield(self, "listener", conn).aload(0).getfield(self, "uuid", uuid)
                     .invokestatic(boss, "a", fromUuid).checkcast(packet).invokevirtual(conn, "b", send);
                    c.labelBinding(ret).return_();
                    // 다시 보일 때: 보스바 새로 추가
                    c.labelBinding(show).aload(0).getfield(self, "hb$hidden", CD_boolean).ifeq(update);
                    c.aload(0).iconst_0().putfield(self, "hb$hidden", CD_boolean);
                    c.aload(0).getfield(self, "listener", conn).aload(3).checkcast(battle)
                     .invokestatic(boss, "a", fromBattle).checkcast(packet).invokevirtual(conn, "b", send).return_();
                    // 평소: 이름(내용)만 갱신 (원본 동작)
                    c.labelBinding(update).aload(0).getfield(self, "listener", conn).aload(3).checkcast(battle)
                     .invokestatic(boss, "c", fromBattle).checkcast(packet).invokevirtual(conn, "b", send).return_();
                }));
            } else cb.with(ce);
        }).andThen(ClassTransform.endHandler(cb -> cb.withField("hb$hidden", CD_boolean, ClassFile.ACC_PRIVATE))));
        if (!patched[0]) throw new IllegalStateException("update(Color, Component) not found");
        Files.write(entry, bytes);
        jar.close();
        System.out.println("patched " + out);
    }
}

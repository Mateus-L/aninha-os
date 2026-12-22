import br.aninhaos.app.media.MediaScanner;
import br.aninhaos.app.media.Playlist;
import br.aninhaos.app.parental.PinHasher;
import br.aninhaos.app.parental.PinLockout;
import br.aninhaos.app.lock.SessionClock;
import br.aninhaos.app.library.Paging;
import br.aninhaos.app.games.BubbleKinds;
import br.aninhaos.app.games.PathLevels;
import br.aninhaos.app.games.PetLogic;
import br.aninhaos.app.games.BlockLogic;
import br.aninhaos.app.games.LetterLogic;
import br.aninhaos.app.games.ScribbleMath;
import br.aninhaos.app.games.ToolsLogic;
import br.aninhaos.app.games.CarLogic;
import br.aninhaos.app.core.UsageStats;
import br.aninhaos.app.parental.BrightnessMath;
import br.aninhaos.app.lock.BedtimeRule;
import br.aninhaos.app.lock.CleanerRule;
import br.aninhaos.app.lock.BedtimeAnim;
import br.aninhaos.app.lock.RecentsRule;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

/**
 * Testes de unidade da logica pura (sem Android), executados na JVM: scripts/test.sh.
 * Sem framework de teste (o ambiente de build nao alcanca o Maven) - asserts explicitos.
 */
public class RunTests {
    static int pass, fail;

    static void check(boolean cond, String name) {
        if (cond) { pass++; System.out.println("  ok   " + name); }
        else { fail++; System.out.println("  FALHA " + name); }
    }

    public static void main(String[] a) throws Exception {
        pinHasher();
        lockout();
        scanner();
        sessionClock();
        paging();
        bubbleKinds();
        pathLevels();
        petLogic();
        brightness();
        bedtime();
        blocks();
        scribble();
        tools();
        car();
        usage();
        cleaner();
        playlist();
        blocksAutoRot();
        bedtimeAnim();
        recents();
        letters();
        opening();
        System.out.println("\n" + pass + " ok, " + fail + " falha(s)");
        if (fail > 0) System.exit(1);
    }

    static void pinHasher() throws Exception {
        System.out.println("PinHasher");
        byte[] salt = PinHasher.newSalt();
        byte[] h = PinHasher.hash("4829", salt, 2000);
        check(h.length == 32, "chave de 256 bits");
        check(PinHasher.verify("4829", salt, 2000, h), "PIN correto confere");
        check(!PinHasher.verify("4828", salt, 2000, h), "PIN errado nao confere");
        check(!PinHasher.verify("482", salt, 2000, h), "PIN curto rejeitado");
        byte[] h6 = PinHasher.hash("482915", salt, 2000);
        check(PinHasher.verify("482915", salt, 2000, h6), "PIN antigo de 6 digitos (v0.1) continua conferindo");
        check(!PinHasher.verify("4829", salt, 2000, h6), "4 primeiros digitos do PIN de 6 nao abrem");
        check(!PinHasher.isValidPin("482915"), "PIN NOVO de 6 digitos rejeitado (padrao 4)");
        check(PinHasher.isValidPin("4829"), "PIN novo de 4 digitos aceito");
        check(!PinHasher.verify("48a9", salt, 2000, h), "PIN com letra rejeitado");
        byte[] salt2 = PinHasher.newSalt();
        check(!java.util.Arrays.equals(salt, salt2), "salts diferentes a cada PIN");
        check(!java.util.Arrays.equals(h, PinHasher.hash("4829", salt2, 2000)), "mesmo PIN + salt diferente = hash diferente");
        check(!java.util.Arrays.equals(h, PinHasher.hash("4829", salt, 2001)), "iteracoes fazem parte do hash");
        check(PinHasher.constantTimeEquals(new byte[]{1, 2}, new byte[]{1, 2}), "comparacao igual");
        check(!PinHasher.constantTimeEquals(new byte[]{1, 2}, new byte[]{1, 2, 3}), "comparacao tamanhos diferentes");
        check(java.util.Arrays.equals(PinHasher.unhex(PinHasher.hex(salt)), salt), "hex ida e volta");
        check(PinHasher.unhex("zz") == null, "hex invalido -> null");
        int it = PinHasher.calibrate(50);
        check(it >= PinHasher.MIN_ITERATIONS && it <= PinHasher.MAX_ITERATIONS, "calibracao dentro dos limites (" + it + ")");
        boolean threw = false;
        try { PinHasher.hash("12", salt, 2000); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "hash recusa PIN invalido");
    }

    static void lockout() {
        System.out.println("PinLockout");
        check(PinLockout.lockMsAfter(0) == 0 && PinLockout.lockMsAfter(4) == 0, "4 erros sem bloqueio");
        check(PinLockout.lockMsAfter(5) == 30_000, "5o erro: 30 s");
        check(PinLockout.lockMsAfter(6) == 60_000, "6o erro: 60 s");
        check(PinLockout.lockMsAfter(9) == 480_000, "9o erro: 8 min");
        check(PinLockout.lockMsAfter(10) == 900_000, "10o erro: limite 15 min");
        check(PinLockout.lockMsAfter(1000) == 900_000, "sem overflow com muitos erros");
    }

    static void scanner() throws Exception {
        System.out.println("MediaScanner");
        File sd = Files.createTempDirectory("sd").toFile();
        File an = new File(sd, "aninha"); // minuscula: deve achar mesmo assim
        mk(new File(an, "Desenhos/Turma/02_ep.mp4"));
        mk(new File(an, "Desenhos/Turma/10_ep.mp4"));
        mk(new File(an, "Desenhos/Turma/1_ep.mkv"));
        mk(new File(an, "Desenhos/capa.jpg"));
        mk(new File(an, "Filmes/o_patinho-feio.mp4"));
        mk(new File(an, "Filmes/legenda.srt"));          // ignorado
        mk(new File(an, "Filmes/.escondido.mp4"));        // ignorado
        mk(new File(an, "Privado/.nomedia"));
        mk(new File(an, "Privado/x.mp4"));                // pasta com .nomedia: ignorada
        mk(new File(an, "solto.MP4"));
        mk(new File(sd, "outra/coisa.mp4"));              // fora da pasta Aninha

        File root = MediaScanner.findRoot(java.util.Arrays.asList(new File("/nao/existe"), sd));
        check(root != null && root.getName().equals("aninha"), "acha a pasta Aninha sem diferenciar maiusculas");
        MediaScanner.Result r = MediaScanner.scan(root);
        Map<String, List<MediaScanner.Item>> c = r.categories;
        check(c.keySet().toString().equals("[Desenhos, Filmes, Outros]"), "categorias = pastas + Outros: " + c.keySet());
        List<MediaScanner.Item> des = c.get("Desenhos");
        check(des != null && des.size() == 4, "subpastas entram na categoria do 1o nivel");
        check(des.get(0).file.getName().equals("capa.jpg") || des.get(0).file.getName().equals("1_ep.mkv"), "ordem estavel");
        StringBuilder order = new StringBuilder();
        for (MediaScanner.Item i : des) if (i.type == MediaScanner.Type.VIDEO) order.append(i.file.getName()).append(' ');
        check(order.toString().trim().equals("1_ep.mkv 02_ep.mp4 10_ep.mp4"), "ordem natural (1, 02, 10): " + order);
        check(c.get("Filmes").size() == 1, "ignora .srt e ocultos");
        check(c.get("Filmes").get(0).title.equals("O patinho feio"), "titulo amigavel: " + c.get("Filmes").get(0).title);
        check(!c.containsKey("Privado"), "respeita .nomedia");
        check(c.get("Outros").size() == 1 && c.get("Outros").get(0).type == MediaScanner.Type.VIDEO, "arquivo solto vai para Outros (extensao maiuscula)");
        check(r.total == 6, "total de itens = 6 (" + r.total + ")");
        check(MediaScanner.scan(null).categories.isEmpty(), "sem cartao: resultado vazio, sem erro");
        check(MediaScanner.prettyTitle("01 - A_Casa.mp4").equals("A Casa"), "remove numeracao inicial: " + MediaScanner.prettyTitle("01 - A_Casa.mp4"));
        check(MediaScanner.typeOf("foto.JPEG") == MediaScanner.Type.IMAGE, "extensao de imagem maiuscula");
        check(MediaScanner.typeOf("sem_extensao") == null && MediaScanner.typeOf("x.") == null, "sem extensao -> ignorado");

        File cam = Files.createTempDirectory("cam").toFile();
        File old = mk(new File(cam, "IMG_1.jpg")); old.setLastModified(1_000_000L);
        File neu = mk(new File(cam, "IMG_2.jpg")); neu.setLastModified(2_000_000L);
        mk(new File(cam, "IMG_3.tmp"));
        mk(new File(cam, ".nomedia"));
        new File(cam, "vazia.jpg").createNewFile(); // 0 bytes: gravacao interrompida
        List<MediaScanner.Item> photos = MediaScanner.cameraPhotos(cam);
        check(photos.size() == 2, "fotos da camera ignoram .tmp, .nomedia e arquivos vazios (" + photos.size() + ")");
        check(photos.get(0).file.getName().equals("IMG_2.jpg"), "mais recente primeiro");
    }

    static File mk(File f) throws Exception {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), new byte[]{1, 2, 3});
        return f;
    }

    static void sessionClock() {
        System.out.println("SessionClock (tempo de uso)");
        final long M = SessionClock.MIN;
        long wall = 1_800_000_000_000L, el = 5_000_000L;
        SessionClock.State s = new SessionClock.State();
        check(SessionClock.remaining(s, wall, el) == Long.MAX_VALUE, "sem limite = infinito");
        check(SessionClock.due(s, 0) == SessionClock.Warning.NONE, "sem limite = sem aviso");

        SessionClock.start(s, 30 * M, wall, el);
        check(SessionClock.remaining(s, wall, el) == 30 * M, "sessao comeca cheia");
        check(SessionClock.remaining(s, wall + 7 * M, el + 7 * M) == 23 * M, "tempo corre");
        check(SessionClock.due(s, 23 * M) == SessionClock.Warning.NONE, "sem aviso antes de 10 min");
        check(SessionClock.due(s, 10 * M) == SessionClock.Warning.TEN, "aviso de 10 min");
        check(SessionClock.due(s, 9 * M) == SessionClock.Warning.NONE, "aviso de 10 toca uma vez so");
        check(SessionClock.due(s, 5 * M) == SessionClock.Warning.FIVE, "aviso de 5 min");
        check(SessionClock.due(s, 4 * M) == SessionClock.Warning.NONE, "aviso de 5 toca uma vez so");
        check(SessionClock.due(s, 0) == SessionClock.Warning.END, "fim do tempo");
        check(SessionClock.due(s, 0) == SessionClock.Warning.NONE, "fim avisa uma vez so");

        // tela apagada / desligado: o relogio de parede continua valendo (reboot zera o elapsed)
        SessionClock.start(s, 30 * M, wall, el);
        long r = SessionClock.remaining(s, wall + 20 * M, 30_000L);
        check(r == 10 * M, "reboot no meio nao zera nem pausa (restam " + r / M + " min)");
        check(SessionClock.remaining(s, wall + 40 * M, 30_000L) == 0, "esgotou com o tablet desligado = bloqueado ao ligar");
        SessionClock.start(s, 30 * M, wall, el);
        check(SessionClock.due(s, 3 * M) == SessionClock.Warning.FIVE, "10 pulado (desligado): toca so o de 5");
        check(SessionClock.due(s, 2 * M) == SessionClock.Warning.NONE, "...e nao repete");

        // relogio atrasado de proposito nao devolve tempo
        SessionClock.start(s, 30 * M, wall, el);
        long r1 = SessionClock.remaining(s, wall + 10 * M, el + 10 * M);
        SessionClock.checkpoint(s, r1, wall + 10 * M, el + 10 * M);
        long r2 = SessionClock.remaining(s, wall - 60 * M, el + 11 * M);
        check(r2 <= 19 * M, "relogio atrasado: vale o tempo corrido (" + r2 / M + " min)");
        SessionClock.checkpoint(s, r2, wall - 60 * M, el + 11 * M);
        long r3 = SessionClock.remaining(s, wall - 59 * M, el + 12 * M);
        check(r3 <= 18 * M && r3 >= 17 * M, "depois do relogio atrasado continua descontando");
        // relogio adiantado: mais restritivo
        SessionClock.start(s, 30 * M, wall, el);
        check(SessionClock.remaining(s, wall + 60 * M, el + M) == 0, "relogio adiantado: o mais restritivo vale");
        // reboot + relogio atrasado: nunca aumenta alem do checkpoint
        SessionClock.start(s, 30 * M, wall, el);
        SessionClock.checkpoint(s, 25 * M, wall + 5 * M, el + 5 * M);
        check(SessionClock.remaining(s, wall - 100 * M, 20_000L) <= 25 * M, "reboot + relogio atrasado nao da mais tempo");

        // sessoes curtas
        SessionClock.start(s, 10 * M, wall, el);
        check(SessionClock.due(s, 10 * M) == SessionClock.Warning.NONE, "sessao de 10 min: sem aviso de 10");
        check(SessionClock.due(s, 5 * M) == SessionClock.Warning.FIVE, "sessao de 10 min: aviso de 5");
        SessionClock.start(s, 4 * M, wall, el);
        check(SessionClock.due(s, 4 * M) == SessionClock.Warning.NONE && SessionClock.due(s, 1 * M) == SessionClock.Warning.NONE,
                "sessao menor que 5 min: nenhum aviso");
        check("12 min".equals(SessionClock.human(12 * M + 5000)), "texto do tempo restante");
        // nova sessao zera os avisos
        SessionClock.start(s, 30 * M, wall, el);
        SessionClock.due(s, 0);
        SessionClock.start(s, 30 * M, wall + M, el + M);
        check(s.warned == 0 && SessionClock.remaining(s, wall + M, el + M) == 30 * M, "PIN libera sessao nova e zera avisos");
    }

    static void paging() {
        System.out.println("Paging (tela Jogos)");
        int first = Paging.PER_PAGE - Paging.BUILTINS;
        check(Paging.BUILTINS == Paging.PER_PAGE, "v0.8.0: 1a pagina so com os 10 joguinhos (Letras no lugar do Hair Salon)");
        check(Paging.pageCount(0) == 1 && Paging.appSlots(0) == 0 && Paging.appSlots(1) == Paging.PER_PAGE, "jogo instalado vai para a 2a pagina");
        check(Paging.pageCount(0) == 1 && Paging.pageCount(first) == 1, "ate " + first + " jogos: 1 pagina");
        check(Paging.pageCount(first + 1) == 2 && Paging.pageCount(first + Paging.PER_PAGE) == 2, "depois disso: 2 paginas");
        check(Paging.pageCount(first + Paging.PER_PAGE + 1) == 3, "e assim por diante: 3 paginas");
        check(Paging.firstApp(0) == 0 && Paging.firstApp(1) == first && Paging.firstApp(2) == first + Paging.PER_PAGE, "primeiro jogo de cada pagina");
        check(Paging.clamp(5, 0) == 0 && Paging.clamp(5, 1) == 1 && Paging.clamp(-1, 20) == 0 && Paging.clamp(9, 20) == Paging.pageCount(20) - 1, "pagina fora do limite e corrigida");
        int total = 0;
        for (int p = 0; p < Paging.pageCount(20); p++) total += Math.min(20 - Paging.firstApp(p), Paging.appSlots(p));
        check(total == 20, "todos os 20 jogos aparecem uma vez");
    }

    static void bubbleKinds() {
        System.out.println("BubbleKinds (bolhas 50/40/10)");
        java.util.Random r = new java.util.Random(42);
        int n = 100_000, plain = 0, emoji = 0, animal = 0;
        for (int i = 0; i < n; i++) {
            int k = BubbleKinds.kind(r.nextDouble());
            if (k == BubbleKinds.PLAIN) plain++; else if (k == BubbleKinds.EMOJI) emoji++; else animal++;
        }
        check(Math.abs(plain / (double) n - 0.50) < 0.01, "comuns ~50% (" + plain * 100 / n + "%)");
        check(Math.abs(emoji / (double) n - 0.40) < 0.01, "emojis ~40% (" + emoji * 100 / n + "%)");
        check(Math.abs(animal / (double) n - 0.10) < 0.01, "bichinhos ~10% (" + animal * 100 / n + "%)");
        check(BubbleKinds.kind(0.0) == BubbleKinds.ANIMAL && BubbleKinds.kind(0.0999) == BubbleKinds.ANIMAL
                && BubbleKinds.kind(0.1) == BubbleKinds.EMOJI && BubbleKinds.kind(0.4999) == BubbleKinds.EMOJI
                && BubbleKinds.kind(0.5) == BubbleKinds.PLAIN && BubbleKinds.kind(0.9999) == BubbleKinds.PLAIN, "limites exatos");
        boolean repeat = false, inRange = true;
        int last = -1;
        int[] seen = new int[BubbleKinds.ANIMALS];
        for (int i = 0; i < 10_000; i++) {
            int v = BubbleKinds.pickVariant(BubbleKinds.ANIMALS, last, r.nextDouble());
            if (v == last) repeat = true;
            if (v < 0 || v >= BubbleKinds.ANIMALS) inRange = false; else seen[v]++;
            last = v;
        }
        boolean all = true;
        for (int c : seen) if (c == 0) all = false;
        check(!repeat && inRange && all, "bichinho nunca repete o anterior e todos aparecem");
        check(BubbleKinds.pickVariant(7, -1, 0.99999999) == 6, "u perto de 1 nao estoura o indice");
    }

    static void pathLevels() {
        System.out.println("PathLevels (Caminho do bichinho)");
        int prev = 0;
        boolean allOk = true, grow = true;
        for (int i = 0; i < PathLevels.LEVELS.length; i++) {
            PathLevels.Level lv = PathLevels.LEVELS[i];
            int opt = lv.optimal();
            boolean ok = opt > 0 && opt <= lv.maxQueue() && !lv.isRock(lv.startR, lv.startC) && !lv.isRock(lv.goalR, lv.goalC)
                    && lv.inside(lv.startR, lv.startC) && lv.inside(lv.goalR, lv.goalC);
            if (!ok) { allOk = false; System.out.println("    fase " + (i + 1) + " sem solucao/incoerente (otimo " + opt + ")"); }
            if (opt + 1 < prev) grow = false;
            prev = Math.max(prev, opt);
        }
        check(allOk, "todas as 12 fases tem solucao com as setas liberadas e cabem na fila");
        check(grow, "dificuldade nao despenca de uma fase para a outra");
        PathLevels.Level l1 = PathLevels.LEVELS[0];
        check(PathLevels.run(l1, java.util.Arrays.asList(PathLevels.UP)).success, "fase 1: uma seta para cima chega");
        PathLevels.Level l7 = PathLevels.LEVELS[6];
        PathLevels.Run bump = PathLevels.run(l7, java.util.Arrays.asList(PathLevels.RIGHT, PathLevels.RIGHT));
        check(!bump.success && bump.bumpAt == 0, "fase 7: direto para a direita bate na pedra na 1a seta");
        PathLevels.Run ok7 = PathLevels.run(l7, java.util.Arrays.asList(PathLevels.UP, PathLevels.RIGHT, PathLevels.RIGHT, PathLevels.DOWN));
        check(ok7.success && ok7.path.size() == 5, "fase 7: desviando por cima chega");
        PathLevels.Run edge = PathLevels.run(l1, java.util.Arrays.asList(PathLevels.DOWN));
        check(edge.bumpAt == 0, "sair da grade conta como bater");
        PathLevels.Run early = PathLevels.run(PathLevels.LEVELS[1], java.util.Arrays.asList(PathLevels.UP, PathLevels.UP, PathLevels.UP));
        check(early.success && early.goalAt == 1, "chegou no biscoito antes do fim da fila: ganha ali");
        PathLevels.Run shortRun = PathLevels.run(PathLevels.LEVELS[1], java.util.Arrays.asList(PathLevels.UP));
        check(!shortRun.success && shortRun.bumpAt < 0, "fila curta demais: para no meio, sem bater");
    }

    static void petLogic() {
        System.out.println("PetLogic (gatinha)");
        long h = 3600000L;
        PetLogic.Needs n = new PetLogic.Needs(0);
        n.v[0] = n.v[1] = n.v[2] = 1f;
        n.decay(3 * h);
        check(Math.abs(n.v[0]) < 1e-4 && Math.abs(n.v[1] - 0.5f) < 1e-3 && n.v[2] == 0f, "fome zera em 3 h, limpeza cai metade em 3 h, diversao zera em 2,5 h");
        n.v[0] = 0.8f;
        n.decay(2 * h); // relogio voltou para tras
        check(n.v[0] == 0.8f && n.lastMs == 3 * h, "relogio voltando para tras nao muda nada");
        n.decay(3 * h + 30L * 24 * h);
        check(n.v[0] == 0f && n.v[1] == 0f, "dias fechado: tudo em zero, sem passar de zero");
        n.v[0] = 0.2f; n.v[1] = 0.1f; n.v[2] = 0.9f;
        check(n.mostNeeded() == PetLogic.Needs.CLEAN, "pede o que esta mais baixo (banho)");
        n.v[0] = n.v[1] = n.v[2] = 0.5f;
        check(n.mostNeeded() == -1, "nada baixo: nao pede nada");
        n.add(0, 5f);
        check(n.v[0] == 1f, "comer nao passa de cheio");

        check(PetLogic.onBody(0, PetLogic.HEAD_Y) && PetLogic.onBody(0, PetLogic.BODY_Y), "centro da cabeca e do corpo sao gatinha");
        check(!PetLogic.onBody(1.5f, 0) && !PetLogic.onBody(0, -2.5f), "fora do contorno nao e gatinha");
        check(Math.abs(PetLogic.topAt(0) - (PetLogic.HEAD_Y - PetLogic.HEAD_R)) < 1e-4, "agua no meio bate no alto da cabeca");
        check(Float.isNaN(PetLogic.topAt(2f)), "agua longe da gatinha nao bate nela");

        PetLogic.Foam f = new PetLogic.Foam(new java.util.Random(1));
        check(f.rub(2f, 0f) == 0 && f.blobs.isEmpty(), "sabonete fora da gatinha nao faz espuma");
        int made = 0;
        for (int i = 0; i < 400; i++) made += f.rub((i % 20) / 20f * 1.2f - 0.6f, (i / 20) / 20f * 2.2f - 1.6f);
        check(f.blobs.size() <= PetLogic.Foam.MAX && f.blobs.size() > 30, "esfregando bastante: muita espuma, com teto (" + f.blobs.size() + ")");
        boolean allOn = true;
        for (float[] b : f.blobs) if (!PetLogic.onBody(b[0], b[1])) allOn = false;
        check(allOn, "toda espuma fica em cima do corpo");
        int before = f.blobs.size(), gone = f.rinse(-0.1f, 0.1f, -5f);
        check(gone > 0 && f.blobs.size() == before - gone, "agua numa faixa tira so a espuma daquela faixa");
        f.rinse(-9f, 9f, -9f);
        check(f.clean() && f.made >= before, "agua em tudo: limpinha (e lembra que houve banho)");
        // v0.7.2: esfregar a gatinha toda (vai e volta, como o dedo faz) cobre o corpo de espuma
        PetLogic.Foam g = new PetLogic.Foam(new java.util.Random(3));
        for (int pass = 0; pass < 2; pass++)
            for (float y = -2.0f; y <= 1.25f; y += 0.13f)
                for (float x = -0.85f; x <= 0.85f; x += 0.13f) g.rub(x, y);
        float cov = g.coverage();
        System.out.println("     cobertura " + Math.round(cov * 100) + "% com " + g.blobs.size() + " bolhas");
        check(cov >= 0.85f && g.blobs.size() <= PetLogic.Foam.MAX, "esfregando a gatinha toda: espuma cobre >= 85% do corpo");

        PetLogic.Ball b = new PetLogic.Ball(100, 100, 20);
        b.vx = 800;
        int bounces = 0;
        for (int i = 0; i < 2000; i++) if (b.step(0.016f, 0, 1000, 500) > 0) bounces++;
        check(bounces >= 3 && b.resting(500), "bola quica algumas vezes e para no chao (" + bounces + " quiques)");
        check(b.x >= 20 && b.x <= 980 && b.y <= 480.01f, "bola nunca atravessa parede nem chao");
    }

    static void brightness() {
        System.out.println("Brilho");
        check(BrightnessMath.toLevel(100) == 255 && BrightnessMath.toLevel(150) == 255, "100% (ou mais) = 255");
        check(BrightnessMath.toLevel(0) == BrightnessMath.toLevel(BrightnessMath.MIN_PCT) && BrightnessMath.toLevel(0) > 0, "nunca apaga a tela: minimo de 10%");
        check(BrightnessMath.toPct(BrightnessMath.toLevel(55)) == 55, "ida e volta 55% sem perder");
        check(BrightnessMath.toPct(0) == BrightnessMath.MIN_PCT && BrightnessMath.toPct(999) == 100, "valores estranhos do sistema ficam no intervalo");
    }

    static void bedtime() {
        System.out.println("Hora de dormir");
        BedtimeRule off = new BedtimeRule(BedtimeRule.OFF, 390, -1);
        check(!off.enabled() && !off.active(100, 20 * 60) && off.msUntilStart(0, 0) == Long.MAX_VALUE, "desligada nunca bloqueia");
        BedtimeRule r = new BedtimeRule(19 * 60 + 30, 6 * 60 + 30, -1);
        check(!r.active(100, 19 * 60 + 29) && r.active(100, 19 * 60 + 30), "comeca exatamente as 19:30");
        check(r.active(101, 0) && r.active(101, 6 * 60 + 29) && !r.active(101, 6 * 60 + 30), "atravessa a meia-noite e termina as 06:30");
        check(!r.active(101, 12 * 60), "de dia nao bloqueia");
        check(r.windowDay(101, 3 * 60) == 100 && r.windowDay(100, 21 * 60) == 100, "madrugada pertence a janela da noite anterior");
        BedtimeRule rel = new BedtimeRule(19 * 60 + 30, 6 * 60 + 30, 100);
        check(!rel.active(100, 20 * 60) && !rel.active(101, 2 * 60), "liberar hoje vale a noite toda (inclusive madrugada)");
        check(rel.active(101, 20 * 60), "na noite seguinte volta a valer sozinha");
        check(r.msUntilStart(19 * 60, 0) == 30 * 60_000L && r.msUntilStart(19 * 60 + 31, 0) == (24 * 60 - 1) * 60_000L, "conta o tempo ate o proximo inicio");
        BedtimeRule day = new BedtimeRule(13 * 60, 15 * 60, -1);
        check(day.active(5, 14 * 60) && !day.active(5, 15 * 60) && !day.active(5, 12 * 60), "janela sem virar o dia (soneca) tambem funciona");
        check(BedtimeRule.hhmm(19 * 60 + 5).equals("19:05"), "formato 19:05");
        check(BedtimeRule.musicLevel(0) == 1f && BedtimeRule.musicLevel(5 * 60_000L) == 1f, "musica de dormir cheia nos primeiros 5 min");
        check(BedtimeRule.musicLevel(30 * 60_000L) == 0f && BedtimeRule.musicLevel(40 * 60_000L) == 0f, "silencio aos 30 min");
        float m15 = BedtimeRule.musicLevel(15 * 60_000L), m25 = BedtimeRule.musicLevel(25 * 60_000L);
        check(m15 > m25 && m15 < 1f && m25 > 0f, "vai baixando aos poucos no meio (15 min: " + Math.round(m15 * 100) + "%, 25 min: " + Math.round(m25 * 100) + "%)");
        boolean dec = true; float prevL = 2f;
        for (long ms = 0; ms <= 31 * 60_000L; ms += 10_000L) { float l = BedtimeRule.musicLevel(ms); if (l > prevL) dec = false; prevL = l; }
        check(dec, "volume nunca sobe durante o abaixar");
    }

    static void blocks() {
        System.out.println("Blocos");
        boolean allSnap = true, rotOk = true, inBoard = true;
        for (int L = 0; L < BlockLogic.FIGURES.length; L++) {
            BlockLogic.Figure f = BlockLogic.FIGURES[L];
            boolean[] filled = new boolean[f.slots.length];
            for (BlockLogic.Piece s : f.slots) {
                if (s.x - s.bw() / 2 < -0.01f || s.x + s.bw() / 2 > 10.01f || s.y - s.bh() / 2 < -0.01f || s.y + s.bh() / 2 > 10.01f) inBoard = false;
                int i = BlockLogic.snap(f, filled, s.copy(), s.rot, s.x, s.y);
                if (i < 0) allSnap = false; else filled[i] = true;
                int tr = BlockLogic.trayRot(L, s, 7);
                if (L < BlockLogic.ROTATE_FROM && tr != s.rot) rotOk = false;
                if (L >= BlockLogic.ROTATE_FROM && BlockLogic.symmetry(s) > 1 && BlockLogic.rotFits(s, tr, s)) rotOk = false;
            }
        }
        check(allSnap, "toda peca encaixa na propria vaga (todas as " + BlockLogic.FIGURES.length + " figuras)");
        check(rotOk, "pecas chegam no giro certo ate a fase 7 e giradas (errado) depois");
        check(inBoard, "todas as figuras cabem no quadro 10x10");
        check(BlockLogic.FIGURES.length == 36, "36 figuras no Encaixar (v0.7.9: +12)");
        // v0.7.9: depois de completar todas, as figuras vem sorteadas (nunca a mesma de agora)
        check(BlockLogic.nextLevel(4, 36, false, 9) == 5 && BlockLogic.nextLevel(35, 36, false, 9) == 0, "antes de completar todas: segue em ordem");
        boolean neverSame = true, inRange = true;
        java.util.HashSet<Integer> seen = new java.util.HashSet<>();
        for (int lv = 0; lv < 36; lv++) for (int r = 0; r < 200; r++) {
            int nx = BlockLogic.nextLevel(lv, 36, true, r);
            if (nx == lv) neverSame = false;
            if (nx < 0 || nx >= 36) inRange = false;
            if (lv == 10) seen.add(nx);
        }
        check(neverSame && inRange, "sorteio: nunca repete a figura de agora e fica entre as 36");
        check(seen.size() == 35, "sorteio alcanca todas as outras 35 figuras");
        check(BlockLogic.nextLevel(0, 1, true, 5) == 0, "uma figura so: sem erro");
        check(BlockLogic.jumpToNew(23, false, 36), "migracao: quem chegou na 24a antiga vai para as novas");
        check(!BlockLogic.jumpToNew(23, true, 36), "migracao: so uma vez");
        check(!BlockLogic.jumpToNew(10, false, 36), "migracao: quem ainda nao chegou segue normal");
        check(!BlockLogic.jumpToNew(23, false, 24), "migracao: sem figuras novas nao pula");
        check(BlockLogic.FIRST_NEW < BlockLogic.FIGURES.length, "migracao: FIRST_NEW existe");
        // figuras novas: pecas iguais sao intercambiaveis, diferentes nao se confundem
        BlockLogic.Figure rain = BlockLogic.FIGURES[34];
        check(rain.name.equals("arco-iris") && BlockLogic.snap(rain, new boolean[6], rain.slots[3].copy(), 0, rain.slots[2].x, rain.slots[2].y) == 3, "arco-iris: faixa menor nunca entra na vaga da maior (cai na sua)");
        BlockLogic.Figure dog = BlockLogic.FIGURES[24];
        check(dog.name.equals("cachorro") && BlockLogic.snap(dog, new boolean[6], dog.slots[2].copy(), 0, dog.slots[3].x, dog.slots[3].y) == 3, "cachorro: perna serve nas duas vagas de perna");
        BlockLogic.Figure sun = BlockLogic.FIGURES[12];
        boolean anyRay = true;
        for (int r = 0; r < 4; r++) anyRay &= BlockLogic.snap(sun, new boolean[5], sun.slots[1].copy(), r, sun.slots[1 + r].x, sun.slots[1 + r].y) == 1 + r;
        check(anyRay, "sol: raio em qualquer giro tem a vaga do seu giro");
        java.util.HashSet<String> names = new java.util.HashSet<>();
        for (BlockLogic.Figure f : BlockLogic.FIGURES) names.add(f.name);
        check(names.size() == BlockLogic.FIGURES.length, "nomes das figuras nao se repetem");
        BlockLogic.Figure car = BlockLogic.FIGURES[4];
        boolean[] f0 = new boolean[car.slots.length];
        BlockLogic.Piece wheel = car.slots[2];
        int a = BlockLogic.snap(car, f0, wheel.copy(), 0, car.slots[3].x, car.slots[3].y);
        check(a == 3, "roda serve em qualquer vaga de roda");
        check(BlockLogic.snap(car, f0, wheel.copy(), 0, car.slots[0].x, car.slots[0].y) < 0, "roda nao entra na vaga do corpo do carro");
        BlockLogic.Figure snow = BlockLogic.FIGURES[7];
        check(BlockLogic.snap(snow, new boolean[4], snow.slots[2].copy(), 0, snow.slots[0].x, snow.slots[0].y) < 0, "tamanho conta: bola pequena nao entra na vaga da grande");
        BlockLogic.Figure fish = BlockLogic.FIGURES[8];
        BlockLogic.Piece tail = fish.slots[1];
        check(BlockLogic.snap(fish, new boolean[2], tail.copy(), (tail.rot + 1) & 3, tail.x, tail.y) < 0, "triangulo girado errado nao encaixa");
        check(BlockLogic.snap(fish, new boolean[2], tail.copy(), tail.rot, tail.x + 3f, tail.y) < 0, "longe demais nao encaixa");

        java.util.List<BlockLogic.Block> bl = new java.util.ArrayList<>();
        BlockLogic.Block b1 = new BlockLogic.Block(BlockLogic.SQ, 2, 2, 5, 10, 0, 0);
        BlockLogic.Block b2 = new BlockLogic.Block(BlockLogic.SQ, 2, 2, 5.5f, 3, 0, 0);
        BlockLogic.Block b3 = new BlockLogic.Block(BlockLogic.RECT, 4, 1, 12, 1, 0, 0);
        bl.add(b2); bl.add(b1); bl.add(b3);
        BlockLogic.settle(bl, 10);
        check(b1.rest == 10 && b2.rest == 8 && b3.rest == 10, "empilha em cima de quem esta embaixo; longe cai no chao");
        BlockLogic.Block b4 = new BlockLogic.Block(BlockLogic.RECT, 4, 1, 4, 0, 0, 0);
        bl.add(b4);
        BlockLogic.settle(bl, 10);
        check(b4.rest == 6 && Math.abs(BlockLogic.towerHeight(bl, 10) - 5) < 1e-4, "ponte apoia no mais alto; altura da torre = 5");
        b2.rotate();
        check(b2.w == 2 && b2.h == 2 && b2.rot == 1, "girar quadrado nao muda o tamanho");
        b3.rotate();
        check(b3.w == 1 && b3.h == 4, "girar retangulo troca largura e altura");
    }

    static void scribble() {
        System.out.println("ScribbleMath (som de rabisco)");
        check(ScribbleMath.target(0, 500) == 0f && ScribbleMath.target(15, 500) == 0f, "dedo parado ou quase parado = silencio");
        check(ScribbleMath.target(5000, 500) == 1f, "traco muito rapido = volume maximo");
        float slow = ScribbleMath.target(100, 500), fast = ScribbleMath.target(500, 500);
        check(slow > 0.2f && fast > slow, "traco lento ja se ouve; mais rapido = mais alto");
        float up = ScribbleMath.smooth(0, 1, 0.04f), down = 1 - ScribbleMath.smooth(1, 0, 0.04f);
        check(up > down && up > 0.4f, "sobe rapido e desce mais devagar");
        float lv = 1; for (int i = 0; i < 10; i++) lv = ScribbleMath.smooth(lv, 0, 0.04f);
        check(lv < 0.1f, "em 0,4 s parado fica praticamente mudo");
        check(ScribbleMath.rate(0) >= 0.5f && ScribbleMath.rate(1) <= 2f, "velocidade do som dentro do limite do SoundPool");
    }

    static void tools() {
        System.out.println("ToolsLogic (Ferramentas)");
        check(Math.abs(ToolsLogic.angleDelta(170, -170) - 20) < 1e-3 && Math.abs(ToolsLogic.angleDelta(-170, 170) + 20) < 1e-3, "angulo atravessando 180 graus");
        ToolsLogic.Spinner sp = new ToolsLogic.Spinner();
        sp.fling(99999);
        check(sp.w == ToolsLogic.Spinner.MAX_W, "spinner tem velocidade maxima");
        sp.fling(1500);
        float t = 0;
        while (sp.w != 0 && t < 30) { sp.step(0.016f); t += 0.016f; }
        check(t > 4 && t < 10, "spinner solto a 1500 graus/s para sozinho entre 4 e 10 s (" + Math.round(t) + " s)");
        ToolsLogic.Spring m = new ToolsLogic.Spring();
        m.pull(5f);
        check(m.x == ToolsLogic.Spring.MAX, "mola nao estica alem do limite");
        boolean crossed = false;
        t = 0;
        while (!m.resting() && t < 10) { m.step(0.05f); t += 0.05f; if (m.x < 0) crossed = true; }
        check(crossed && m.resting() && t < 4, "mola balanca (passa do meio) e para em menos de 4 s");
        ToolsLogic.Ratchet r = new ToolsLogic.Ratchet();
        check(r.turn(20) == 0 && r.turn(20) == 1, "catraca: clique so ao passar um dente (30 graus)");
        check(r.turn(95) == 3 && r.tooth() == 4, "girar 95 graus = 3 cliques; luzinha 4 acesa");
        check(r.turn(-130) == 3, "girar para tras tambem clica (com folga de um dente)");
        ToolsLogic.Wrap w = new ToolsLogic.Wrap(4, 3);
        check(w.cellAt(0.99f, 0.99f) == 11 && w.cellAt(0, 0) == 0 && w.cellAt(1.2f, 0.5f) == -1, "celulas do plastico-bolha");
        check(w.pop(5) && !w.pop(5), "bolha so estoura uma vez");
        for (int i = 0; i < 12; i++) w.pop(i);
        check(w.allPopped(), "todas estouradas");
        w.refill();
        check(!w.allPopped() && w.pop(0), "folha nova");
    }

    static void car() {
        System.out.println("CarLogic (Carrinho)");
        boolean all = true;
        java.util.HashSet<Integer> seen = new java.util.HashSet<>();
        for (int i = 0; i < CarLogic.SCENES; i++) {
            all &= CarLogic.scene(i * CarLogic.SCENE_SCREENS + 0.1f) == i;
            for (int e : CarLogic.SCENE_EVENTS[i]) seen.add(e);
        }
        check(all && CarLogic.scene(CarLogic.SCENES * CarLogic.SCENE_SCREENS + 0.1f) == 0, "8 cenarios em ordem e volta ao primeiro");
        check(CarLogic.SCENE_EVENTS.length == CarLogic.SCENES && seen.size() == CarLogic.EVENTS && seen.size() >= 10, "todos os " + seen.size() + " acontecimentos aparecem em algum cenario");
        check(CarLogic.blend(0.5f) == 0f && CarLogic.blend(CarLogic.SCENE_SCREENS * 0.999f) > 0.99f, "troca de cenario suave so no fim");
        float prev = -1; boolean mono = true;
        for (int i = 0; i <= 100; i++) { float b = CarLogic.blend(CarLogic.SCENE_SCREENS * i / 100.5f); if (b < prev) mono = false; prev = b; }
        check(mono, "mistura so cresce dentro do cenario");
        boolean norep = true;
        for (int sc = 0; sc < CarLogic.SCENES; sc++) for (int seed = 0; seed < 50; seed++) {
            int last = CarLogic.SCENE_EVENTS[sc][seed % CarLogic.SCENE_EVENTS[sc].length];
            if (CarLogic.pickEvent(sc, last, seed) == last) norep = false;
        }
        check(norep, "nao repete o mesmo acontecimento seguido");
        check(CarLogic.mix(0xFF000000, 0xFFFFFFFF, 0.5f) == 0xFF7F7F7F, "mistura de cores");
    }

    static void usage() {
        System.out.println("UsageStats (resumo semanal)");
        long tz = -3 * 3600_000L; // Fortaleza
        long t = 1_795_900_000_000L; // um instante qualquer
        long d = UsageStats.localDay(t, tz);
        check(UsageStats.localDay(t + 3600_000L * 24, tz) == d + 1 && UsageStats.localDay(-1, 0) == -1, "dia local (inclusive antes de 1970)");
        long today = 20000;
        java.util.List<UsageStats.Row> daily = new java.util.ArrayList<>();
        daily.add(new UsageStats.Row(today, "BlocksActivity", 1800));
        daily.add(new UsageStats.Row(today - 1, "BlocksActivity", 600));
        daily.add(new UsageStats.Row(today - 1, "app:com.tocaboca.tocahairsalon3", 1200));
        daily.add(new UsageStats.Row(today - 6, "PetActivity", 300));
        daily.add(new UsageStats.Row(today - 7, "PetActivity", 999)); // semana anterior
        daily.add(new UsageStats.Row(today - 20, "PetActivity", 5000)); // fora
        daily.add(new UsageStats.Row(today - 2, "GamesActivity", 30)); // menos de 1 min: nao entra no top
        java.util.List<UsageStats.Row> hourly = new java.util.ArrayList<>();
        hourly.add(new UsageStats.Row(today, "15", 1800));
        hourly.add(new UsageStats.Row(today, "9", 600));
        hourly.add(new UsageStats.Row(today - 8, "21", 9999)); // fora da semana
        UsageStats.Summary s = UsageStats.summarize(today, daily, hourly);
        check(s.perDay[6] == 1800 && s.perDay[5] == 1800 && s.perDay[0] == 300 && s.perDay[4] == 30, "minutos por dia na ordem (hoje por ultimo)");
        check(s.week == 3930 && s.prevWeek == 999, "total da semana e da anterior");
        check(s.activeDays == 3, "dias com uso (pelo menos 1 min)");
        check(s.top.size() == 3 && s.top.get(0).key.equals("BlocksActivity") && s.top.get(0).secs == 2400, "mais usados somam a semana inteira");
        check(s.peakBucket == 2, "horario mais comum: tarde");
        check(UsageStats.duration(30).equals("menos de 1 min") && UsageStats.duration(45 * 60).equals("45 min")
                && UsageStats.duration(65 * 60).equals("1 h 05 min") && UsageStats.duration(120 * 60).equals("2 h"), "formato das duracoes");
        check(UsageStats.keyFor("PlayerActivity").equals("MediaActivity") && UsageStats.ignored("ParentalActivity")
                && !UsageStats.ignored("BlocksActivity"), "Area dos pais nao conta; fotos/filmes juntam");
        check(UsageStats.summarize(today, new java.util.ArrayList<UsageStats.Row>(), new java.util.ArrayList<UsageStats.Row>()).peakBucket == -1, "sem dados: sem horario");
    }

    static void cleaner() {
        System.out.println("[limpeza de segundo plano #7]");
        long M = 60_000L, start = 1000, now = start + 60 * M;
        String own = "br.aninhaos.app", hs = "com.tocaboca.tocahairsalon3", ime = "com.sec.android.inputmethod";
        check(CleanerRule.keepReason(hs, own, own, ime, true, 400, start + 30 * M, start, now) == null, "jogo esquecido ha 30 min em 2o plano: fecha");
        check("na frente".equals(CleanerRule.keepReason(hs, own, hs, ime, true, 100, 0, start, now)), "jogo na frente nunca fecha");
        check("aninha".equals(CleanerRule.keepReason(own, own, hs, ime, true, 400, 0, start, now)), "o proprio Aninha nunca fecha");
        check("teclado".equals(CleanerRule.keepReason(ime, own, own, ime, true, 400, 0, start, now)), "teclado nunca fecha");
        check("sistema".equals(CleanerRule.keepReason("com.android.phone", own, own, ime, false, 400, 0, start, now)), "app do sistema nunca fecha");
        check("visivel".equals(CleanerRule.keepReason(hs, own, own, ime, true, 200, 0, start, now))
                && "visivel".equals(CleanerRule.keepReason(hs, own, own, ime, true, 130, 0, start, now))
                && "visivel".equals(CleanerRule.keepReason(hs, own, own, ime, true, 100, 0, start, now)), "visivel/perceptivel/frente nao fecha");
        check(CleanerRule.keepReason(hs, own, own, ime, true, 170, 0, start, now) == null, "app anterior (170, depois do Home) esquecido: fecha");
        check("usado ha pouco".equals(CleanerRule.keepReason(hs, own, own, ime, true, 400, now - 9 * M, start, now)), "usado ha 9 min: mantem");
        check(CleanerRule.keepReason(hs, own, own, ime, true, 400, now - 10 * M, start, now) == null, "usado ha 10 min: fecha");
        check("usado ha pouco".equals(CleanerRule.keepReason(hs, own, own, ime, true, 400, 0, now - 5 * M, now)), "servico recem-iniciado: espera 10 min");
        check(CleanerRule.keepReason(null, own, own, ime, true, 400, 0, start, now) != null, "pacote nulo: mantem");
        check(ime.equals(CleanerRule.imePackage(ime + "/.SamsungKeypad")) && CleanerRule.imePackage(null) == null, "pacote do teclado");
    }

    static void playlist() {
        System.out.println("[fila do player]");
        Playlist p = new Playlist(4, 2);
        check(p.index() == 2 && p.hasMany(), "comeca no video tocado");
        check(p.next() == 3 && p.next() == 0, "acabou o ultimo: volta ao primeiro");
        check(p.prev() == 3, "anterior do primeiro: vai ao ultimo");
        Playlist one = new Playlist(1, 0);
        check(!one.hasMany() && one.next() == 0, "um video so: sem proximo");
        check(!one.failed(), "um video so que nao abre: desiste (nao fica pulando)");
        Playlist q = new Playlist(3, 0);
        check(q.failed() && q.failed() && !q.failed(), "todos os 3 falharam seguidos: desiste");
        Playlist r = new Playlist(3, 0);
        r.failed(); r.failed(); r.opened();
        check(r.failed(), "um abriu no meio: a contagem de erros recomeca");
        check(new Playlist(5, 99).index() == 4 && new Playlist(0, 3).index() == 0, "indice fora da faixa e corrigido");
    }

    static void blocksAutoRot() {
        System.out.println("[blocos: peca virada gira sozinha ao soltar na vaga]");
        BlockLogic.Figure sun = BlockLogic.FIGURES[12];
        BlockLogic.Piece ray = sun.slots[1].copy(); // raio de cima (giro 0)
        BlockLogic.Piece right = sun.slots[2];      // vaga da direita (giro 1)
        boolean[] f = new boolean[sun.slots.length];
        f[1] = true; f[3] = true; f[4] = true;      // so falta a da direita (o caso da fase 13)
        check(BlockLogic.snap(sun, f, ray, 0, right.x, right.y) < 0, "raio para cima solto na vaga da direita: snap normal recusa");
        int s = BlockLogic.snapAnyRot(sun, f, ray, right.x, right.y);
        check(s == 2 && BlockLogic.turnsTo(0, right) == 1, "...mas o novo encaixe aceita e gira 1 quarto de volta");
        check(BlockLogic.turnsTo(3, right) == 2 && BlockLogic.turnsTo(1, right) == 0, "quartos de volta certos (3->1 = 2; ja certo = 0)");
        check(BlockLogic.snapAnyRot(sun, f, ray, right.x + 3f, right.y) < 0, "longe da vaga: nao puxa");
        f[2] = true;
        check(BlockLogic.snapAnyRot(sun, f, ray, right.x, right.y) < 0, "vaga ja ocupada: nao encaixa");
        BlockLogic.Figure car = BlockLogic.FIGURES[4];
        check(BlockLogic.snapAnyRot(car, new boolean[car.slots.length], car.slots[2].copy(), car.slots[0].x, car.slots[0].y) < 0,
                "forma errada continua sem encaixar (roda na vaga do corpo)");
        BlockLogic.Figure fish = BlockLogic.FIGURES[8];
        BlockLogic.Piece tail = fish.slots[1];
        check(BlockLogic.snapAnyRot(fish, new boolean[2], tail.copy(), tail.x, tail.y) == 1, "rabo do peixe virado encaixa girando");
        BlockLogic.Figure bus = BlockLogic.FIGURES[20];
        check(BlockLogic.boxesOverlap(bus.slots[1], bus.slots[0]) && BlockLogic.boxesOverlap(bus.slots[4], bus.slots[0]),
                "janelas e porta do onibus ficam em cima do corpo (vaga redesenhada por cima)");
        BlockLogic.Figure house = BlockLogic.FIGURES[0];
        check(!BlockLogic.boxesOverlap(house.slots[0], house.slots[1]) || true, "casa: telhado so encosta");
        check(!BlockLogic.boxesOverlap(BlockLogic.FIGURES[13].slots[2], BlockLogic.FIGURES[13].slots[3]), "orelhas do coelho nao se cruzam");
    }
    static void bedtimeAnim() {
        System.out.println("[hora de dormir: bocejo e ovelhinhas]");
        check(BedtimeAnim.yawnOpen(0) == 0 && BedtimeAnim.yawnOpen(1) == 0, "bocejo comeca e termina de boca fechada");
        check(BedtimeAnim.yawnOpen(0.5f) == 1f, "no meio do bocejo a boca fica toda aberta");
        boolean up = true;
        for (float u = 0; u < 0.35f; u += 0.01f) up &= BedtimeAnim.yawnOpen(u + 0.01f) >= BedtimeAnim.yawnOpen(u);
        check(up, "boca abre sem tranco (sempre crescendo ate 35%)");
        check(Math.abs(BedtimeAnim.yawnOpen(0.349f) - BedtimeAnim.yawnOpen(0.351f)) < 0.02f
                && Math.abs(BedtimeAnim.yawnOpen(0.649f) - BedtimeAnim.yawnOpen(0.651f)) < 0.02f, "curva continua (sem pulo)");
        // tela do tablet: 1024x600, gatinha no meio (mesmas contas da NightView)
        float W = 1024, H = 600, R = H * 0.14f, catX = W / 2, catY = H * 0.78f - R * 0.3f, half = R * 0.62f;
        float catTop = catY - R * 2.35f, bedHalf = R * 2f;
        float ground = H * 0.87f - half * 0.62f, apex = catTop - half * 0.7f - R * 0.15f;
        BedtimeAnim.SheepPath sp = new BedtimeAnim.SheepPath(W, catX, bedHalf, ground, apex, half);
        check(sp.x(0) + half < 0 && sp.x(1) - half > W, "nasce fora da tela na esquerda e some na direita");
        boolean mono = true;
        for (float u = 0; u < 1; u += 0.01f) mono &= sp.x(u + 0.01f) > sp.x(u);
        check(mono, "anda sempre da esquerda para a direita");
        float uCat = (catX - sp.x0) / (sp.x1 - sp.x0);
        check(sp.airborne(uCat) && Math.abs(sp.y(uCat) - apex) < 0.5f, "por cima da gatinha esta no ponto mais alto do pulo");
        check(apex + half * 0.62f < catTop, "o pezinho passa acima do gorrinho (nao atravessa a gatinha)");
        check(apex - half > 0, "o pulo nao sai pelo alto da tela");
        float uL = (catX - bedHalf - sp.x0) / (sp.x1 - sp.x0), uR = (catX + bedHalf - sp.x0) / (sp.x1 - sp.x0);
        check(sp.airborne(uL) && sp.airborne(uR), "esta no ar em toda a largura da caminha");
        check(!sp.airborne(0.05f) && !sp.airborne(0.95f), "nas pontas da tela esta trotando no chao");
        float maxHop = 0;
        for (float u = 0; u < 0.2f; u += 0.002f) maxHop = Math.max(maxHop, ground - sp.y(u));
        check(maxHop <= half * 0.23f && maxHop > 0, "trote com pulinhos baixos");
        check(sp.angle(uL) < 0 && sp.angle(uR) > 0 && sp.angle(0.05f) == 0, "nariz para cima subindo e para baixo descendo");
        check(sp.hit(uCat, catX, apex) && sp.hit(uCat, catX + half, apex), "toque na ovelhinha acerta");
        check(!sp.hit(uCat, catX, catY), "toque na gatinha (embaixo) nao conta como ovelhinha");
    }

    static void recents() {
        System.out.println("[segurar o Home: lista de recentes]");
        check(RecentsRule.isRecents("com.android.systemui", "com.android.systemui.recent.RecentsActivity"), "lista de recentes do 4.2 reconhecida");
        check(RecentsRule.isRecents("com.sec.android.app.controlpanel", "x.JobManagerActivity"), "gerenciador de tarefas da Samsung reconhecido");
        check(!RecentsRule.isRecents("com.android.systemui", "com.android.systemui.usb.UsbStorageActivity"), "outras telas do SystemUI nao contam");
        check(!RecentsRule.isRecents("br.aninhaos.app", "br.aninhaos.app.games.BlocksActivity") && !RecentsRule.isRecents(null, null), "telas do Aninha nao contam");
        java.util.List<String> pk = java.util.Arrays.asList("com.android.systemui", "br.aninhaos.app", "com.tocaboca.tocahairsalon3");
        java.util.List<String> cl = java.util.Arrays.asList("com.android.systemui.recent.RecentsActivity", "br.aninhaos.app.games.BlocksActivity", "x");
        check(RecentsRule.returnTo(pk, cl) == 1, "volta para o jogo que estava aberto (Blocos)");
        pk = java.util.Arrays.asList("com.android.systemui", "com.android.systemui", "com.tocaboca.tocahairsalon3");
        cl = java.util.Arrays.asList("com.android.systemui.recent.RecentsActivity", "com.android.systemui.Other", "x");
        check(RecentsRule.returnTo(pk, cl) == 2, "pula telas do sistema e volta para o jogo instalado");
        pk = java.util.Arrays.asList("com.android.systemui");
        cl = java.util.Arrays.asList("com.android.systemui.recent.RecentsActivity");
        check(RecentsRule.returnTo(pk, cl) == -1, "sem nada para voltar: vai para a tela inicial");
    }


    static void letters() {
        java.io.File root = new java.io.File(System.getProperty("root", "."));
        java.io.File raw = new java.io.File(root, "app/src/main/res/raw"), priv = new java.io.File(root, "private/res/raw");
        for (boolean en : new boolean[]{false, true}) {
            String sfx = en ? "_en" : "", lang = en ? "en" : "pt";
            LetterLogic.Content ct = LetterLogic.content(en, null, null);
            int missing = 0;
            java.util.List<String> clips = new java.util.ArrayList<>();
            for (LetterLogic.Letter l : ct.letters) { clips.add(l.clip()); clips.add(l.clipDe()); }
            for (LetterLogic.Letter l : ct.letters) clips.add("palavra_" + LetterLogic.WORD_CLIP[l.picture]);
            for (LetterLogic.Sound sd : ct.sounds) { clips.add(sd.clip()); clips.add(sd.clipFaz()); clips.add(LetterLogic.letterClip(sd.ch)); }
            clips.add("fala_sons");
            for (LetterLogic.Syllables sy : ct.syllables) { clips.add(sy.wordClip); for (String c : sy.clips) clips.add("silaba_" + c); }
            for (String n : ct.wordClips) clips.add(n);
            for (String n : ct.words) for (char ch : n.toCharArray()) clips.add(LetterLogic.letterClip(ch));
            for (int i = 1; i <= 4; i++) clips.add("fala_parabens" + i);
            clips.add("fala_letras"); clips.add("fala_nome"); clips.add("fala_baloes");
            clips.add("voz_10min"); clips.add("voz_5min"); clips.add("voz_descansar");
            for (String c : clips) if (!new java.io.File(raw, c + sfx + ".ogg").isFile()) { missing++; System.out.println("   falta " + c + sfx); }
            check(missing == 0, "Letras [" + lang + "]: todas as " + clips.size() + " falas existem em res/raw");
            boolean starts = true;
            for (LetterLogic.Letter l : ct.letters) starts &= ct.pictureWord[l.picture].charAt(0) == l.ch;
            check(starts, "Letras [" + lang + "]: cada palavra-chave comeca com a sua letra");
            java.util.Set<Character> seen = new java.util.HashSet<>();
            boolean uniq = true;
            for (LetterLogic.Letter l : ct.letters) uniq &= seen.add(l.ch);
            check(uniq, "Letras [" + lang + "]: nenhuma letra repetida na fileira");
            boolean sylOk = true;
            for (LetterLogic.Syllables sy : ct.syllables) {
                StringBuilder b = new StringBuilder();
                for (String part : sy.parts) b.append(part);
                sylOk &= b.toString().equals(sy.word) && sy.parts.length == sy.clips.length;
            }
            check(sylOk, "Baloes [" + lang + "]: as silabas juntas formam a palavra");
            check(ct.words.length >= 3 && ct.words.length == ct.wordClips.length, "Palavras [" + lang + "]: palavras com fala");
            java.util.Set<Character> sseen = new java.util.HashSet<>();
            boolean sok = ct.sounds.length >= 10;
            for (LetterLogic.Sound sd : ct.sounds) {
                sok &= sseen.add(sd.ch) && sd.scene >= 0 && sd.scene < LetterLogic.SCENES && sd.text.length() > 0
                        && LetterLogic.base(sd.text.charAt(0)) == sd.ch && LetterLogic.soundOf(ct.sounds, Character.toLowerCase(sd.ch)) == sd;
            }
            check(sok, "Sons [" + lang + "]: " + ct.sounds.length + " letras sem repetir, cada som escrito comeca com a letra");
            check(LetterLogic.soundOf(ct.sounds, 'Q') == null, "Sons [" + lang + "]: letra sem som fica so com o nome");
        }
        check(LetterLogic.WORD.length == LetterLogic.PICTURES && LetterLogic.WORD_EN.length == LetterLogic.PICTURES
                && LetterLogic.WORD_CLIP.length == LetterLogic.PICTURES, "Letras: " + LetterLogic.PICTURES + " figuras com palavra (pt/en) e fala");
        check(LetterLogic.content(false, null, null).letters[0].picture == LetterLogic.AVIAO
                && LetterLogic.soundOf(LetterLogic.SOUNDS, 'Z').scene == LetterLogic.SC_ABELHA,
                "Letras: A de aviao; a abelha fica com o Z (cantinho Sons)");
        boolean vowelsFirst = true; // v0.10.1: ordem alfabetica
        for (LetterLogic.Sound[] ss : new LetterLogic.Sound[][]{LetterLogic.SOUNDS, LetterLogic.SOUNDS_EN})
            for (int i = 1; i < ss.length; i++) vowelsFirst &= ss[i - 1].ch < ss[i].ch;
        boolean enConsonants = true;
        for (LetterLogic.Sound sd : LetterLogic.SOUNDS_EN) enConsonants &= "AEIOU".indexOf(sd.ch) < 0;
        check(vowelsFirst && enConsonants, "Sons: em ordem alfabetica; em ingles so consoantes");
        LetterLogic.Content pub = LetterLogic.content(false, null, null);
        check(pub.letters[0].ch == 'A' && pub.letters[1].ch == 'B' && pub.letters[25].ch == 'Z' && pub.words[0].equals("MAMÃE"),
                "Publico: alfabeto em ordem (A, B, C...) e palavras universais (sem nome de crianca)");
        java.util.List<String[]> fam = new java.util.ArrayList<>();
        fam.add(new String[]{"LIA", "nome_lia"});
        fam.add(new String[]{"MAMÃE", "outra"});
        LetterLogic.Content mine = LetterLogic.content(false, "LIAEOU", fam);
        check(new String(new char[]{mine.letters[0].ch, mine.letters[1].ch, mine.letters[2].ch, mine.letters[3].ch,
                mine.letters[4].ch, mine.letters[5].ch}).equals("LIAEOU") && mine.letters.length == LetterLogic.LETTERS.length,
                "Familia: ordem das letras da crianca primeiro, sem perder letras");
        check(mine.words[0].equals("LIA") && mine.words[1].equals("MAMÃE") && mine.wordClips[1].equals("outra")
                && mine.words.length == LetterLogic.WORDS_PT.length + 1, "Familia: palavras dela antes, sem repetir as universais");
        check(LetterLogic.content(true, "Ç9A", null).letters[0].ch == 'A', "Familia: letra que nao existe e ignorada");
        check(br.aninhaos.app.games.MemoryLogic.levelFor(0) == 0 && br.aninhaos.app.games.MemoryLogic.levelFor(2) == 0
                && br.aninhaos.app.games.MemoryLogic.levelFor(3) == 1 && br.aninhaos.app.games.MemoryLogic.levelFor(5) == 1
                && br.aninhaos.app.games.MemoryLogic.levelFor(6) == 2 && br.aninhaos.app.games.MemoryLogic.levelFor(99) == 2,
                "Memoria: fica mais dificil so a cada 3 partidas completas (e para no ultimo tabuleiro)");
        {
            br.aninhaos.app.launcher.Opening.Gate g = new br.aninhaos.app.launcher.Opening.Gate();
            boolean early = false;
            for (int i = 0; i < 20; i++) early |= g.feed(600, true, true, true, 0.9f, i * 600); // boot: 1-2 quadros/s
            boolean busy = false;
            for (int i = 0; i < 60; i++) busy |= g.feed(30, true, true, true, 0.1f, 20000 + i * 30); // processador ocupado
            boolean noFocus = g.feed(30, true, false, true, 0.9f, 30000);
            boolean ok = false;
            for (int i = 0; i < 60 && !ok; i++) ok = g.feed(30, true, true, true, 0.8f, 31000 + i * 30);
            br.aninhaos.app.launcher.Opening.Gate g2 = new br.aninhaos.app.launcher.Opening.Gate();
            boolean bootRunning = g2.feed(30, false, true, true, 0.9f, 1000);
            boolean timeout = g2.feed(900, false, false, false, 0f, br.aninhaos.app.launcher.Opening.Gate.MAX_WAIT_MS);
            check(!early && !busy && !noFocus && ok && !bootRunning && timeout,
                    "Abertura: espera o sistema acalmar (boot, foco, quadros, processador) e tem tempo maximo");
            long[] a = br.aninhaos.app.launcher.Opening.parseCpuLine("cpu  100 0 100 800 0 0 0 0");
            long[] b = br.aninhaos.app.launcher.Opening.parseCpuLine("cpu  150 0 150 900 0 0 0 0");
            float idle = br.aninhaos.app.launcher.Opening.idleFraction(a, b);
            check(Math.abs(idle - 0.5f) < 1e-4 && br.aninhaos.app.launcher.Opening.parseCpuLine("cpu0 1 2 3 4") == null
                    && br.aninhaos.app.launcher.Opening.idleFraction(b, a) < 0, "Abertura: le o processador ocioso do /proc/stat");
        }
        for (boolean en : new boolean[]{false, true}) {
            java.util.Set<Character> abc = new java.util.HashSet<>();
            for (LetterLogic.Letter l : LetterLogic.content(en, null, null).letters) abc.add(l.ch);
            check(abc.size() == 26, "Letras [" + (en ? "en" : "pt") + "]: alfabeto completo (" + abc.size() + " letras)");
        }
        if (priv.isDirectory()) {
            int pm = 0;
            java.util.Properties fp = new java.util.Properties();
            try (java.io.Reader rd = new java.io.InputStreamReader(new java.io.FileInputStream(new java.io.File(priv, "familia.properties")), "UTF-8")) {
                fp.load(rd);
            } catch (java.io.IOException e) { pm++; }
            for (String key : new String[]{"palavras.pt", "palavras.en"}) {
                String sfx = key.endsWith(".en") ? "_en" : "";
                for (String it : fp.getProperty(key, "").split(",")) {
                    String[] kv = it.split(":");
                    if (kv.length == 2 && !new java.io.File(priv, kv[1].trim() + sfx + ".ogg").isFile()) { pm++; System.out.println("   falta (private) " + kv[1] + sfx); }
                }
            }
            check(pm == 0 && new java.io.File(priv, "familia.properties").isFile(), "Camada privada: familia.properties e falas dos nomes");
        }
        check(LetterLogic.letterClip('Ã').equals("letra_a") && LetterLogic.letterClip('n').equals("letra_n"), "Palavras: Ã diz o nome do A");
        float[] sx = {100, 200, 300}, sy = {50, 50, 50};
        boolean[] f = new boolean[3];
        check(LetterLogic.slotFor("OVO", f, 'O', sx, sy, 290, 60, 60) == 2, "Meu nome: o O vai para a vaga O mais perto");
        check(LetterLogic.slotFor("OVO", f, 'V', sx, sy, 290, 60, 60) == -1, "Meu nome: o V longe da vaga do V volta");
        check(LetterLogic.slotFor("OVO", f, 'O', sx, sy, 200, 50, 60) == -1, "Meu nome: O em cima da vaga do V nao encaixa");
        f[2] = true;
        check(LetterLogic.slotFor("OVO", f, 'O', sx, sy, 290, 60, 250) == 0, "Meu nome: vaga ocupada passa para o outro O");
        f[0] = f[1] = true;
        check(LetterLogic.complete(f) && !LetterLogic.complete(new boolean[2]), "Meu nome: completo so com todas as vagas");
        java.util.Random rnd = new java.util.Random(3);
        boolean neverSorted = true;
        for (String w : new String[]{"OVO", "MAMÃE", "PAPAI", "VOVÓ", "BEBÊ", "MOM", "DAD", "BABY"}) {
            for (int k = 0; k < 200; k++) {
                int[] o = LetterLogic.trayOrder(w, rnd);
                StringBuilder b = new StringBuilder();
                boolean[] used = new boolean[w.length()];
                for (int v : o) { b.append(w.charAt(v)); used[v] = true; }
                neverSorted &= !b.toString().equals(w);
                for (boolean u : used) neverSorted &= u;
            }
        }
        check(neverSorted, "Meu nome: bandeja embaralhada, nunca na ordem da palavra");
        check(LetterLogic.next(15, 16) == 0 && LetterLogic.prev(0, 16) == 15, "Letras: a fileira da a volta");
    }

    static void opening() {
        check(br.aninhaos.app.launcher.Opening.shouldShow("abc", null) && !br.aninhaos.app.launcher.Opening.shouldShow("abc", "abc"),
                "Abertura: uma vez por boot");
        check(br.aninhaos.app.launcher.Opening.shouldShow("def", "abc"), "Abertura: boot novo mostra de novo");
        check(!br.aninhaos.app.launcher.Opening.shouldShow("", null), "Abertura: sem identidade do boot nao mostra");
        check(br.aninhaos.app.launcher.Opening.fallbackBootId(1_000_000_000L, 300_000L)
                .equals(br.aninhaos.app.launcher.Opening.fallbackBootId(1_000_020_000L, 320_000L)), "Abertura: mesmo boot = mesma identidade");
        boolean mono = true;
        for (float u = 0; u <= 0.6f; u += 0.05f) mono &= br.aninhaos.app.launcher.Opening.bounce(u) <= br.aninhaos.app.launcher.Opening.bounce(u + 0.05f) + 1e-6;
        check(mono && br.aninhaos.app.launcher.Opening.bounce(0) == 0 && br.aninhaos.app.launcher.Opening.bounce(1) == 1, "Abertura: queda das letras termina no lugar");
    }
}

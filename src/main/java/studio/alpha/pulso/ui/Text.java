package studio.alpha.pulso.ui;

import android.app.LocaleManager;
import android.content.Context;
import android.os.LocaleList;
import java.util.Locale;
import studio.alpha.pulso.dsp.Groove;

final class Text {
    enum Key {
        KICK, SNARE, HAT, FREE_TEMPO, COMPRESSED, PLAY, APPROX, FOUR_FLOOR, BACKBEAT, HALF_TIME, ACOUSTIC,
        FREE_RHYTHM, HINT, BACKGROUND, REACTIVE, REACTIVE_NOTE, LAYOUT, BLURRED, PILLS, FREE, INTENSITY,
        INTENSITY_NOTE, CALM, CALM_NOTE, SYNC_SECTION, SYNC, SYNC_NOTE, FPS_NOTE, MOTION, MOTION_NOTE, SAFE,
        SAFE_NOTE, ADVANCED, ADVANCED_NOTE, SIZE, BLUR, RESET, LOWER, RAISE, RESTORE,
        DETECTION, BLEND, BLEND_NOTE, DEEP, DEEP_NOTE, LIGHT, LIGHT_NOTE, CLASSIC, CLASSIC_NOTE, LEAD, SLOW
    }

    private static final String[] EN = {
        "Kick", "Snare", "Hi-hat", "Free tempo", "Compressed output: audio not readable", "Play a song",
        "approximate sync", "Four on the floor", "Backbeat", "Half-time", "Acoustic", "Free rhythm",
        "Tap a circle to show or hide it on the background", "Background", "Reactive background",
        "The gradient follows the music", "Layout", "Blurred", "Pills", "Free", "Intensity",
        "Above 100 % it adds brightness and contrast", "Calm mode", "Keeps the motion with half the light",
        "Sync and performance", "Sync", "If the light runs ahead of the sound, raise it",
        "Smoother, uses a little more battery", "Over animated covers",
        "Experimental: brings the light to the cover video", "Respect the status bar",
        "Off: the pills go right to the edge, full screen", "Advanced", "Size and blur of each element in this layout",
        "Size", "Blur", "Reset this layout", "Lower: %s", "Raise: %s", "Restore: %s",
        "Detection", "Combined", "Both networks together: the best balance across genres. Uses more battery", "Precise",
        "Large network only: excels at real drums, less at electronic music", "Light",
        "Small network: uses very little and still performs well", "No AI",
        "Volume jumps by frequency: mixes up instruments easily", "Audio ahead on this phone: %s",
        "This phone cannot keep up with the large network; Light is in use",
    };

    private static final String[] ES = {
        "Bombo", "Caja", "Hi-hat", "Tempo libre", "Salida comprimida: sin acceso al audio", "Reproduce una canción",
        "sincronía aproximada", "Bombo a cada tiempo", "Caja en 2 y 4", "Medio tiempo", "Acústico", "Ritmo libre",
        "Toca un círculo para mostrarlo u ocultarlo en el fondo", "Fondo", "Fondo reactivo",
        "El gradiente sigue la música", "Esquema", "Difuminado", "Píldoras", "Libre", "Intensidad",
        "Por encima del 100 % añade brillo y contraste", "Modo tranquilo", "Mantiene el movimiento con la mitad de luz",
        "Sincronía y rendimiento", "Sincronía", "Si la luz se adelanta al sonido, súbela",
        "Más fluido, gasta algo más de batería", "Sobre portadas animadas",
        "Experimental: lleva la luz al video de la portada", "Respetar la barra de estado",
        "Apagado: las píldoras van al borde, a pantalla completa", "Avanzado",
        "Tamaño y difuminado de cada elemento de este esquema", "Tamaño", "Difuminado", "Restablecer este esquema",
        "Bajar: %s", "Subir: %s", "Restaurar: %s",
        "Detección", "Combinada", "Las dos redes juntas: el mejor equilibrio entre géneros. Gasta más batería", "Precisa",
        "Solo la red grande: destaca con batería real y menos en música electrónica", "Ligera",
        "Red pequeña: gasta muy poco y aun así rinde bien", "Sin IA",
        "Saltos de volumen por frecuencia: confunde instrumentos con facilidad",
        "Audio por adelantado en este teléfono: %s", "El teléfono no da abasto con la red grande; se usa Ligera",
    };

    private static final String[] PT = {
        "Bumbo", "Caixa", "Chimbal", "Tempo livre", "Saída comprimida: sem acesso ao áudio", "Toque uma música",
        "sincronia aproximada", "Bumbo em todos os tempos", "Caixa no 2 e no 4", "Meio tempo", "Acústico", "Ritmo livre",
        "Toque em um círculo para mostrá-lo ou ocultá-lo no fundo", "Fundo", "Fundo reativo",
        "O gradiente acompanha a música", "Esquema", "Desfocado", "Pílulas", "Livre", "Intensidade",
        "Acima de 100 % adiciona brilho e contraste", "Modo calmo", "Mantém o movimento com metade da luz",
        "Sincronia e desempenho", "Sincronia", "Se a luz se adiantar ao som, aumente",
        "Mais fluido, gasta um pouco mais de bateria", "Sobre capas animadas",
        "Experimental: leva a luz ao vídeo da capa", "Respeitar a barra de status",
        "Desativado: as pílulas vão até a borda, em tela cheia", "Avançado",
        "Tamanho e desfoque de cada elemento deste esquema", "Tamanho", "Desfoque", "Redefinir este esquema",
        "Diminuir: %s", "Aumentar: %s", "Restaurar: %s",
        "Detecção", "Combinada", "As duas redes juntas: o melhor equilíbrio entre gêneros. Gasta mais bateria", "Precisa",
        "Só a rede grande: destaca-se com bateria real e menos em música eletrônica", "Leve",
        "Rede pequena: gasta muito pouco e ainda rende bem", "Sem IA",
        "Saltos de volume por frequência: confunde instrumentos com facilidade", "Áudio adiantado neste telefone: %s",
        "O telefone não dá conta da rede grande; usando Leve",
    };

    private static final String[] FR = {
        "Grosse caisse", "Caisse claire", "Charleston", "Tempo libre", "Sortie compressée : audio illisible",
        "Lancez un morceau", "synchro approximative", "Grosse caisse à chaque temps", "Caisse claire sur 2 et 4",
        "Half-time", "Acoustique", "Rythme libre", "Touchez un cercle pour l’afficher ou le masquer sur le fond", "Fond",
        "Fond réactif", "Le dégradé suit la musique", "Disposition", "Flou", "Pilules", "Libre", "Intensité",
        "Au-delà de 100 %, ajoute luminosité et contraste", "Mode calme",
        "Garde le mouvement avec moitié moins de lumière", "Synchro et performances", "Synchro",
        "Si la lumière devance le son, augmentez-la", "Plus fluide, consomme un peu plus de batterie",
        "Sur les pochettes animées", "Expérimental : projette la lumière sur la vidéo de la pochette",
        "Respecter la barre d’état", "Désactivé : les pilules vont jusqu’au bord, en plein écran", "Avancé",
        "Taille et flou de chaque élément de cette disposition", "Taille", "Flou", "Réinitialiser cette disposition",
        "Diminuer : %s", "Augmenter : %s", "Rétablir : %s",
        "Détection", "Combinée",
        "Les deux réseaux ensemble : le meilleur équilibre entre les genres. Consomme plus de batterie", "Précise",
        "Grand réseau seul : excelle avec une vraie batterie, moins en musique électronique", "Légère",
        "Petit réseau : consomme très peu et reste efficace", "Sans IA",
        "Sauts de volume par fréquence : confond facilement les instruments", "Avance audio sur ce téléphone : %s",
        "Ce téléphone ne suit pas avec le grand réseau ; Légère est utilisée",
    };

    private static final String[] DE = {
        "Kick", "Snare", "Hi-Hat", "Freies Tempo", "Komprimierte Ausgabe: Audio nicht lesbar", "Spiele einen Song ab",
        "ungefähre Synchronisation", "Kick auf jedem Schlag", "Snare auf 2 und 4", "Half-Time", "Akustisch",
        "Freier Rhythmus", "Tippe auf einen Kreis, um ihn im Hintergrund ein- oder auszublenden", "Hintergrund",
        "Reaktiver Hintergrund", "Der Verlauf folgt der Musik", "Anordnung", "Weich", "Pillen", "Frei", "Intensität",
        "Über 100 % mehr Helligkeit und Kontrast", "Ruhiger Modus", "Behält die Bewegung bei halbem Licht",
        "Synchronisation und Leistung", "Synchronisation", "Wenn das Licht dem Ton vorauseilt, erhöhen",
        "Flüssiger, braucht etwas mehr Akku", "Über animierten Covern",
        "Experimentell: bringt das Licht auf das Cover-Video", "Statusleiste beachten",
        "Aus: Die Pillen reichen im Vollbild bis zum Rand", "Erweitert",
        "Größe und Unschärfe jedes Elements dieser Anordnung", "Größe", "Unschärfe", "Diese Anordnung zurücksetzen",
        "Verringern: %s", "Erhöhen: %s", "Zurücksetzen: %s",
        "Erkennung", "Kombiniert", "Beide Netze zusammen: die beste Balance zwischen den Genres. Braucht mehr Akku",
        "Präzise", "Nur das große Netz: stark bei echtem Schlagzeug, schwächer bei elektronischer Musik", "Leicht",
        "Kleines Netz: braucht sehr wenig und arbeitet trotzdem gut", "Ohne KI",
        "Lautstärkesprünge nach Frequenz: verwechselt Instrumente leicht", "Audiovorlauf auf diesem Gerät: %s",
        "Das große Netz ist für dieses Gerät zu langsam; Leicht wird verwendet",
    };

    private static final String[] IT = {
        "Cassa", "Rullante", "Hi-hat", "Tempo libero", "Uscita compressa: audio non leggibile", "Riproduci un brano",
        "sincronia approssimativa", "Cassa in quattro", "Rullante su 2 e 4", "Half-time", "Acustico", "Ritmo libero",
        "Tocca un cerchio per mostrarlo o nasconderlo sullo sfondo", "Sfondo", "Sfondo reattivo",
        "Il gradiente segue la musica", "Schema", "Sfocato", "Pillole", "Libero", "Intensità",
        "Oltre il 100 % aggiunge luminosità e contrasto", "Modalità calma", "Mantiene il movimento con metà della luce",
        "Sincronia e prestazioni", "Sincronia", "Se la luce anticipa il suono, aumentala",
        "Più fluido, consuma un po’ più di batteria", "Sulle copertine animate",
        "Sperimentale: porta la luce sul video della copertina", "Rispetta la barra di stato",
        "Disattivato: le pillole arrivano al bordo, a schermo intero", "Avanzate",
        "Dimensione e sfocatura di ogni elemento di questo schema", "Dimensione", "Sfocatura", "Ripristina questo schema",
        "Diminuisci: %s", "Aumenta: %s", "Ripristina: %s",
        "Rilevamento", "Combinato", "Le due reti insieme: il miglior equilibrio tra i generi. Consuma più batteria",
        "Preciso", "Solo la rete grande: eccelle con batteria reale, meno con musica elettronica", "Leggero",
        "Rete piccola: consuma pochissimo e rende comunque bene", "Senza IA",
        "Salti di volume per frequenza: confonde facilmente gli strumenti", "Audio in anticipo su questo telefono: %s",
        "Il telefono non regge la rete grande; si usa Leggero",
    };

    private static final String[] RU = {
        "Бочка", "Малый барабан", "Хай-хэт", "Свободный темп", "Сжатый поток: аудио недоступно", "Включите песню",
        "приблизительная синхронизация", "Бочка на каждую долю", "Малый на 2 и 4", "Половинный темп", "Акустика",
        "Свободный ритм", "Нажмите на круг, чтобы показать или скрыть его на фоне", "Фон", "Реактивный фон",
        "Градиент следует за музыкой", "Схема", "Размытая", "Капсулы", "Свободная", "Интенсивность",
        "Выше 100 % добавляет яркость и контраст", "Спокойный режим", "Сохраняет движение, но света вдвое меньше",
        "Синхронизация и производительность", "Синхронизация", "Если свет опережает звук, увеличьте значение",
        "Плавнее, но расходует чуть больше заряда", "Поверх анимированных обложек",
        "Экспериментально: свет на видео обложки", "Учитывать строку состояния",
        "Выкл.: капсулы у самого края, на весь экран", "Дополнительно", "Размер и размытие каждого элемента этой схемы",
        "Размер", "Размытие", "Сбросить эту схему", "Уменьшить: %s", "Увеличить: %s", "Восстановить: %s",
        "Распознавание", "Комбинированное", "Обе сети вместе: лучший баланс между жанрами. Расходует больше заряда",
        "Точное", "Только большая сеть: сильна с живыми ударными, слабее в электронной музыке", "Лёгкое",
        "Малая сеть: расходует очень мало и работает хорошо", "Без ИИ",
        "Скачки громкости по частотам: легко путает инструменты", "Запас звука на этом телефоне: %s",
        "Телефон не справляется с большой сетью; используется Лёгкое",
    };

    private static final String[] TR = {
        "Kick", "Trampet", "Hi-hat", "Serbest tempo", "Sıkıştırılmış çıkış: ses okunamıyor", "Bir şarkı çal",
        "yaklaşık eşzamanlama", "Her vuruşta kick", "2 ve 4’te trampet", "Yarım tempo", "Akustik", "Serbest ritim",
        "Arka planda göstermek veya gizlemek için bir daireye dokun", "Arka plan", "Tepkili arka plan",
        "Gradyan müziği takip eder", "Düzen", "Bulanık", "Haplar", "Serbest", "Yoğunluk",
        "%100’ün üzerinde parlaklık ve kontrast ekler", "Sakin mod", "Hareketi korur, ışığı yarıya indirir",
        "Eşzamanlama ve performans", "Eşzamanlama", "Işık sesten önce geliyorsa artır",
        "Daha akıcı, biraz daha fazla pil harcar", "Hareketli kapakların üzerinde",
        "Deneysel: ışığı kapak videosuna taşır", "Durum çubuğuna uy", "Kapalı: haplar tam ekranda kenara kadar gider",
        "Gelişmiş", "Bu düzendeki her öğenin boyutu ve bulanıklığı", "Boyut", "Bulanıklık", "Bu düzeni sıfırla",
        "Azalt: %s", "Artır: %s", "Geri yükle: %s",
        "Algılama", "Birleşik", "İki ağ birlikte: türler arasında en iyi denge. Daha fazla pil harcar", "Hassas",
        "Yalnızca büyük ağ: gerçek davulda çok iyi, elektronik müzikte daha zayıf", "Hafif",
        "Küçük ağ: çok az harcar, yine de iyi çalışır", "Yapay zekâsız",
        "Frekansa göre ses sıçramaları: enstrümanları kolayca karıştırır", "Bu telefondaki ses önceliği: %s",
        "Telefon büyük ağa yetişemiyor; Hafif kullanılıyor",
    };

    private static final String[] ID = {
        "Kick", "Snare", "Hi-hat", "Tempo bebas", "Keluaran terkompresi: audio tidak terbaca", "Putar sebuah lagu",
        "sinkronisasi perkiraan", "Kick di setiap ketukan", "Snare di ketukan 2 dan 4", "Half-time", "Akustik",
        "Ritme bebas", "Ketuk lingkaran untuk menampilkan atau menyembunyikannya di latar", "Latar belakang",
        "Latar reaktif", "Gradien mengikuti musik", "Tata letak", "Buram", "Pil", "Bebas", "Intensitas",
        "Di atas 100 % menambah kecerahan dan kontras", "Mode tenang", "Mempertahankan gerakan dengan separuh cahaya",
        "Sinkronisasi dan performa", "Sinkronisasi", "Jika cahaya mendahului suara, naikkan",
        "Lebih mulus, sedikit lebih boros baterai", "Di atas sampul animasi",
        "Eksperimental: membawa cahaya ke video sampul", "Ikuti area bilah status",
        "Nonaktif: pil sampai ke tepi, layar penuh", "Lanjutan", "Ukuran dan keburaman setiap elemen di tata letak ini",
        "Ukuran", "Keburaman", "Setel ulang tata letak ini", "Turunkan: %s", "Naikkan: %s", "Pulihkan: %s",
        "Deteksi", "Gabungan", "Kedua jaringan bersama: keseimbangan terbaik antar genre. Lebih boros baterai", "Presisi",
        "Hanya jaringan besar: unggul pada drum asli, kurang pada musik elektronik", "Ringan",
        "Jaringan kecil: sangat hemat dan tetap bagus", "Tanpa AI",
        "Lonjakan volume per frekuensi: mudah tertukar antar instrumen", "Audio di muka pada ponsel ini: %s",
        "Ponsel tidak sanggup menjalankan jaringan besar; memakai Ringan",
    };

    private static final String[] ZH = {
        "底鼓", "军鼓", "踩镲", "自由速度", "压缩输出：无法读取音频", "播放一首歌曲", "同步为近似值", "四拍底鼓", "反拍", "半拍速", "原声", "自由节奏", "点按圆圈可在背景中显示或隐藏",
        "背景", "律动背景", "渐变随音乐变化", "布局", "柔光", "胶囊", "自由", "强度", "超过 100 % 会增加亮度和对比度", "平静模式", "保留动态，光线减半", "同步与性能", "同步",
        "如果光效早于声音，请调高", "更流畅，耗电略增", "覆盖动态封面", "实验性：将光效叠加到封面视频", "避开状态栏", "关闭后胶囊紧贴屏幕边缘，全屏显示", "高级", "此布局中各元素的大小与模糊", "大小",
        "模糊", "重置此布局", "降低：%s", "提高：%s", "恢复：%s",
        "识别", "组合", "两个网络协同：各类曲风中最均衡，耗电较多", "精准", "仅大型网络：擅长真实鼓声，电子音乐稍弱", "轻量", "小型网络：耗电极少，效果依然不错", "无 AI",
        "按频率检测音量突变：容易混淆乐器", "此手机的音频提前量：%s", "手机跟不上大型网络，正在使用“轻量”",
    };

    private static final String[] ZH_HANT = {
        "大鼓", "小鼓", "腳踏鈸", "自由速度", "壓縮輸出：無法讀取音訊", "播放一首歌曲", "同步為近似值", "四拍大鼓", "反拍", "半拍速", "原聲", "自由節奏",
        "點一下圓圈即可在背景中顯示或隱藏", "背景", "律動背景", "漸層隨音樂變化", "版面", "柔光", "膠囊", "自由", "強度", "超過 100 % 會增加亮度與對比", "平靜模式",
        "保留動態，光線減半", "同步與效能", "同步", "如果光效早於聲音，請調高", "更流暢，耗電略增", "覆蓋動態封面", "實驗性：將光效疊加到封面影片", "避開狀態列", "關閉後膠囊緊貼螢幕邊緣，全螢幕顯示",
        "進階", "此版面中各元素的大小與模糊", "大小", "模糊", "重設此版面", "降低：%s", "提高：%s", "還原：%s",
        "辨識", "組合", "兩個網路協同：各類曲風中最均衡，耗電較多", "精準", "僅大型網路：擅長真實鼓聲，電子音樂稍弱", "輕量", "小型網路：耗電極少，效果依然不錯", "無 AI",
        "依頻率偵測音量突變：容易混淆樂器", "此手機的音訊提前量：%s", "手機跟不上大型網路，正在使用「輕量」",
    };

    private static final String[] JA = {
        "キック", "スネア", "ハイハット", "フリーテンポ", "圧縮出力：音声を読み取れません", "曲を再生してください", "同期はおおよそ", "4つ打ち", "バックビート", "ハーフタイム",
        "アコースティック", "フリーリズム", "円をタップすると背景での表示を切り替えられます", "背景", "リアクティブ背景", "グラデーションが音楽に合わせて動きます", "レイアウト", "ぼかし", "カプセル",
        "フリー", "強さ", "100 % を超えると明るさとコントラストが増します", "おだやかモード", "動きはそのまま、光を半分にします", "同期とパフォーマンス", "同期", "光が音より早いときは上げてください",
        "よりなめらか、電池消費が少し増えます", "アニメーションカバーの上に表示", "試験的：カバー動画に光を重ねます", "ステータスバーを避ける", "オフ：カプセルを画面の端に表示（全画面）", "詳細設定",
        "このレイアウトの各要素の大きさとぼかし", "大きさ", "ぼかし", "このレイアウトをリセット", "下げる：%s", "上げる：%s", "元に戻す：%s",
        "検出", "組み合わせ", "2つのネットワークを併用：ジャンルを問わず最もバランスが良い。電池消費は多め", "高精度", "大きいネットワークのみ：生ドラムに強く、電子音楽はやや苦手", "軽量",
        "小さいネットワーク：消費はごくわずかで十分な性能", "AIなし", "周波数ごとの音量変化：楽器を混同しやすい", "この端末の音声先読み：%s", "端末の処理が追いつかないため「軽量」を使用中",
    };

    private static final String[] KO = {
        "킥", "스네어", "하이햇", "자유 템포", "압축 출력: 오디오를 읽을 수 없음", "노래를 재생하세요", "대략적인 동기화", "포 온 더 플로어", "백비트", "하프타임", "어쿠스틱",
        "자유 리듬", "원을 탭하면 배경에서 표시하거나 숨길 수 있습니다", "배경", "반응형 배경", "그라데이션이 음악을 따라 움직입니다", "레이아웃", "흐림", "알약", "자유", "강도",
        "100 %를 넘으면 밝기와 대비가 더해집니다", "차분한 모드", "움직임은 유지하고 빛을 절반으로 줄입니다", "동기화 및 성능", "동기화", "빛이 소리보다 빠르면 값을 높이세요",
        "더 부드럽지만 배터리를 조금 더 사용합니다", "움직이는 커버 위에 표시", "실험적: 커버 영상에 빛을 더합니다", "상태 표시줄 피하기", "끄면 알약이 화면 가장자리에 표시됩니다(전체 화면)",
        "고급", "이 레이아웃의 각 요소 크기와 흐림", "크기", "흐림", "이 레이아웃 초기화", "낮추기: %s", "높이기: %s", "복원: %s",
        "감지", "결합", "두 신경망을 함께 사용: 장르 전반에서 가장 균형 있음. 배터리를 더 사용", "정밀", "큰 신경망만 사용: 실제 드럼에 강하고 전자 음악에는 약함", "가벼움",
        "작은 신경망: 배터리를 거의 쓰지 않으면서 성능도 좋음", "AI 없음", "주파수별 음량 변화: 악기를 쉽게 혼동함", "이 휴대폰의 오디오 선행 시간: %s",
        "휴대폰이 큰 신경망을 감당하지 못해 가벼움을 사용 중",
    };

    private static final String[] CODES = { "en", "es", "pt", "fr", "de", "it", "ru", "tr", "id", "ja", "ko" };
    private static final String[][] TABLES = { EN, ES, PT, FR, DE, IT, RU, TR, ID, JA, KO };

    private final String[] table;

    Text(Context page) { table = choose(preferred(page)); }

    private static LocaleList preferred(Context page) {
        try {
            LocaleManager manager = page.getSystemService(LocaleManager.class);
            LocaleList own = manager.getApplicationLocales();
            LocaleList all = own.isEmpty() ? manager.getSystemLocales() : own;
            if (!all.isEmpty()) return all;
        } catch (RuntimeException unavailable) {  }
        return page.getResources().getConfiguration().getLocales();
    }

    static String[] choose(LocaleList wanted) {
        for (int i = 0; i < wanted.size(); i++) {
            String[] found = table(wanted.get(i));
            if (found != null) return found;
        }
        return EN;
    }

    static String[] table(Locale l) {
        String code = l.getLanguage();
        if (code.equals("zh") || code.equals("yue")) {
            String script = l.getScript(), place = l.getCountry();
            boolean traditional = script.isEmpty() ? place.equals("TW") || place.equals("HK") || place.equals("MO") || code.equals("yue") : script.equals("Hant");
            return traditional ? ZH_HANT : ZH;
        }
        if (code.equals("in")) code = "id";
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(code)) return TABLES[i];
        return null;
    }

    String of(Key key) { return table[key.ordinal()]; }
    String of(Key key, String name) { return of(key).replace("%s", name); }

    String groove(Groove g) {
        switch (g) {
            case FOUR_FLOOR: return of(Key.FOUR_FLOOR);
            case BACKBEAT: return of(Key.BACKBEAT);
            case HALF_TIME: return of(Key.HALF_TIME);
            case DEMBOW: return "Dembow";
            case ACOUSTIC: return of(Key.ACOUSTIC);
            default: return of(Key.FREE_RHYTHM);
        }
    }
}
